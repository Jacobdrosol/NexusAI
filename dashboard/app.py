"""Flask application factory for the NexusAI dashboard."""
from __future__ import annotations

import json
import os
import time
from datetime import timedelta
from pathlib import Path

from flask import Flask, g, jsonify, redirect, render_template, request, session, url_for
from flask_login import LoginManager, current_user, login_required, logout_user
from flask_wtf.csrf import CSRFProtect

from dashboard.db import get_db, init_db
from dashboard.models import User

_TEMPLATES_DIR = Path(__file__).parent / "templates"
_STATIC_DIR = Path(__file__).parent / "static"
_DATA_DIR = Path(__file__).parent.parent / "data"
_FLEET_FAILURE_CATEGORIES = frozenset(
    {"policy", "output_contract", "timeout", "authentication", "transport", "model", "other"}
)
_FLEET_RUNTIME_REASON_CODES = frozenset(
    {"runtime_probe_not_ready", "browser_session_unavailable", "cli_authentication_required"}
)
_FLEET_HEALTH_SUMMARY_SOURCE = "control_plane_fleet_summary_v1"
_OPERATIONAL_QUALITY_SNAPSHOT_SOURCE = "control_plane_operational_quality_v1"


def _fleet_health_failure_categories(task: object) -> dict[str, int]:
    """Extract only the fixed, aggregate failure signal from a health task."""
    if not isinstance(task, dict):
        return {}
    payload = task.get("payload")
    if not isinstance(payload, dict):
        return {}
    raw_events = payload.get("monitoring_events")
    if isinstance(raw_events, str):
        try:
            events = json.loads(raw_events)
        except (TypeError, ValueError):
            return {}
    elif isinstance(raw_events, dict):
        events = raw_events
    else:
        return {}
    if not isinstance(events, dict):
        return {}
    task_summary = events.get("tasks")
    categories = task_summary.get("recent_failed_by_category") if isinstance(task_summary, dict) else None
    if not isinstance(categories, dict):
        return {}

    safe_categories: dict[str, int] = {}
    for name, count in categories.items():
        label = str(name or "").strip().lower()
        if label not in _FLEET_FAILURE_CATEGORIES:
            continue
        try:
            value = int(count)
        except (TypeError, ValueError):
            continue
        if 0 < value <= 1_000_000:
            safe_categories[label] = value
    return dict(sorted(safe_categories.items()))


def _fleet_runtime_attention_details(payload: object) -> list[dict[str, object]]:
    """Extract a short, fixed-vocabulary operator summary from fleet health data."""
    if not isinstance(payload, dict):
        return []
    workers = payload.get("workers")
    if not isinstance(workers, dict):
        return []
    attention = workers.get("runtime_attention")
    if not isinstance(attention, list):
        return []

    details: list[dict[str, object]] = []
    for item in attention[:12]:
        if not isinstance(item, dict):
            continue
        worker_id = str(item.get("worker_id") or "").strip()[:120]
        raw_reason_codes = item.get("reason_codes")
        if not isinstance(raw_reason_codes, list):
            continue
        reason_codes = [
            code
            for code in (str(value).strip() for value in raw_reason_codes)
            if code in _FLEET_RUNTIME_REASON_CODES
        ]
        if worker_id and reason_codes:
            details.append({"worker_id": worker_id, "reason_codes": reason_codes})
    return details


def create_app() -> Flask:
    """Create and configure the Flask application."""
    app = Flask(
        __name__,
        template_folder=str(_TEMPLATES_DIR),
        static_folder=str(_STATIC_DIR),
    )

    # Secret key — must be set via env var in production
    app.config["SECRET_KEY"] = os.environ.get(
        "NEXUSAI_SECRET_KEY", "dev-secret-change-in-production"
    )
    app.config["SESSION_COOKIE_HTTPONLY"] = True
    app.config["SESSION_COOKIE_SAMESITE"] = "Lax"
    app.config["WTF_CSRF_ENABLED"] = True
    app.config["PERMANENT_SESSION_LIFETIME"] = timedelta(minutes=60)

    @app.context_processor
    def _inject_provider_labels():
        """Expose operator-configurable provider display names to templates.

        Set NEXUSAI_PROVIDER_LABELS to a JSON object, e.g.
        {"openai": "Gecko X3"} to relabel a provider without changing dispatch.
        """
        import json as _json

        raw = (os.environ.get("NEXUSAI_PROVIDER_LABELS") or "").strip()
        labels = {}
        if raw:
            try:
                parsed = _json.loads(raw)
                if isinstance(parsed, dict):
                    labels = {str(k).strip().lower(): str(v) for k, v in parsed.items()}
            except Exception:
                labels = {}
        return {"provider_labels": labels}

    slow_request_threshold = float(os.environ.get("DASHBOARD_SLOW_REQUEST_SECONDS", "1.5"))

    # Initialise extensions
    csrf = CSRFProtect(app)
    login_manager = LoginManager(app)
    login_manager.login_view = "auth.login_get"  # type: ignore[assignment]
    login_manager.login_message = ""  # suppress the default "please log in" flash
    login_manager.login_message_category = "error"

    @login_manager.user_loader
    def load_user(user_id: str):
        """Load a user from the database by ID."""
        db = get_db()
        try:
            return db.get(User, int(user_id))
        finally:
            db.close()

    # Initialise database
    init_db()

    # Initialise settings singleton so dashboard/settings.py can use it
    from shared.settings_manager import SettingsManager as _SM
    _SM.instance(db_path=str(_DATA_DIR / "nexusai.db"))

    # Register blueprints
    from dashboard.auth import api_login_post, api_logout_post, bp as auth_bp
    from dashboard.onboarding import bp as onboarding_bp
    from dashboard.routes.bots import bp as bots_bp
    from dashboard.routes.chat import bp as chat_bp
    from dashboard.routes.connections import bp as connections_bp
    from dashboard.routes.events import bp as events_bp
    from dashboard.routes.memory import bp as memory_bp
    from dashboard.routes.pipelines import bp as pipelines_bp
    from dashboard.routes.platform_ai import bp as platform_ai_bp
    from dashboard.routes.projects import bp as projects_bp
    from dashboard.routes.schedules import bp as schedules_bp
    from dashboard.routes.supervision import bp as supervision_bp
    from dashboard.routes.tasks import bp as tasks_bp
    from dashboard.routes.ticket_sources import bp as ticket_sources_bp
    from dashboard.routes.users import bp as users_bp
    from dashboard.routes.vault import bp as vault_bp
    from dashboard.routes.work import bp as work_bp
    from dashboard.routes.workers import bp as workers_bp
    from dashboard.settings import bp as settings_bp

    app.register_blueprint(auth_bp)
    app.register_blueprint(onboarding_bp)
    app.register_blueprint(workers_bp)
    app.register_blueprint(bots_bp)
    app.register_blueprint(tasks_bp)
    app.register_blueprint(work_bp)
    app.register_blueprint(projects_bp)
    app.register_blueprint(pipelines_bp)
    app.register_blueprint(schedules_bp)
    app.register_blueprint(supervision_bp)
    app.register_blueprint(platform_ai_bp)
    app.register_blueprint(chat_bp)
    app.register_blueprint(memory_bp)
    app.register_blueprint(connections_bp)
    app.register_blueprint(vault_bp)
    app.register_blueprint(ticket_sources_bp)
    app.register_blueprint(users_bp)
    app.register_blueprint(events_bp)
    app.register_blueprint(settings_bp)

    # Exempt SSE from CSRF (it's GET-only)
    csrf.exempt(events_bp)
    csrf.exempt(api_login_post)
    csrf.exempt(api_logout_post)

    # Main blueprint for overview + root redirect
    from flask import Blueprint

    main_bp = Blueprint("main", __name__)

    def _cp_list_tasks_safe(cp, **kwargs):
        try:
            return cp.list_tasks(**kwargs)
        except TypeError:
            return cp.list_tasks()

    def _cp_get_fleet_summary_safe(cp, **kwargs):
        try:
            return cp.get_fleet_summary(**kwargs)
        except TypeError:
            return cp.get_fleet_summary()

    @main_bp.get("/")
    @login_required
    def index():
        """Overview / home page."""
        from dashboard.bot_launch import launchable_bots
        from dashboard.bot_launch_visibility import blocked_launch_bot_ids
        from dashboard.bot_tooling_status import build_bot_tooling_status
        from dashboard.cp_client import get_cp_client
        from dashboard.models import User

        cp = get_cp_client()
        cp_health_ok = cp.health()
        cp_workers = cp.list_workers()
        cp_bots = cp.list_bots()
        cp_projects = cp.list_projects()
        cp_tasks = _cp_list_tasks_safe(cp, limit=200, include_content=False, timeout=1.0)
        cp_endpoint_checks = cp.probe_paths(
            ["/health", "/v1/projects", "/v1/bots", "/v1/workers"]
        )
        cp_auth_ok = (
            cp_workers is not None and cp_bots is not None and cp_projects is not None
        )
        cp_available = cp_auth_ok or cp_tasks is not None
        overview_launch_bots = launchable_bots(cp_bots or [], surface="overview")
        enabled_bot_readiness = []
        bot_readiness_unavailable = False
        worker_probes_unavailable = False
        schedules_unavailable = False
        worker_runtime_attention = None
        worker_runtime_ready = None
        fleet_runtime_attention_details = []
        active_schedules = 0
        failed_schedule_runs = 0
        fleet_health_report = None
        operational_quality_report = None

        if cp_available:
            workers = cp_workers or []
            bots = cp_bots or []
            tasks = cp_tasks or []
            worker_rows = workers
            probe_payload = None
            probe_getter = getattr(cp, "list_worker_probes", None)
            if callable(probe_getter):
                probe_payload = probe_getter()
                if isinstance(probe_payload, dict):
                    from dashboard.routes.workers import _with_worker_probe_views

                    worker_rows = _with_worker_probe_views(workers, probe_payload)
                else:
                    worker_probes_unavailable = True
            else:
                worker_probes_unavailable = True

            fleet_summary_getter = getattr(cp, "get_fleet_summary", None)
            if callable(fleet_summary_getter):
                fleet_runtime_attention_details = _fleet_runtime_attention_details(
                    _cp_get_fleet_summary_safe(cp, timeout=1.0)
                )

            schedule_getter = getattr(cp, "list_schedules", None)
            if callable(schedule_getter):
                schedule_payload = schedule_getter(limit=100)
                if isinstance(schedule_payload, dict):
                    schedules = [
                        item for item in (schedule_payload.get("schedules") or []) if isinstance(item, dict)
                    ]
                    active_schedules = sum(
                        1 for schedule in schedules if str(schedule.get("status") or "").lower() == "active"
                    )
                    failed_schedule_runs = sum(
                        1
                        for schedule in schedules
                        if str(schedule.get("last_run_status") or "").lower() == "failed"
                    )
                else:
                    schedules_unavailable = True
            else:
                schedules_unavailable = True

            if not schedules_unavailable:
                fleet_health_schedules = [
                    schedule
                    for schedule in schedules
                    if isinstance(schedule.get("metadata"), dict)
                    and isinstance(schedule["metadata"].get("system_payload_source"), dict)
                    and str(schedule["metadata"]["system_payload_source"].get("type") or "")
                    == _FLEET_HEALTH_SUMMARY_SOURCE
                ]
                latest_fleet_health_schedule = max(
                    fleet_health_schedules,
                    key=lambda schedule: str(schedule.get("updated_at") or schedule.get("created_at") or ""),
                    default=None,
                )
                if latest_fleet_health_schedule is not None:
                    run_getter = getattr(cp, "list_schedule_runs", None)
                    if callable(run_getter):
                        run_payload = run_getter(str(latest_fleet_health_schedule.get("id") or ""), limit=1)
                        runs = run_payload.get("runs") if isinstance(run_payload, dict) else None
                        latest_run = runs[0] if isinstance(runs, list) and runs else None
                        if isinstance(latest_run, dict):
                            fleet_health_report = {
                                "run_status": str(latest_run.get("status") or "unknown"),
                                "finished_at": str(latest_run.get("finished_at") or ""),
                                "schedule_id": str(latest_fleet_health_schedule.get("id") or ""),
                            }
                            task_id = str(latest_run.get("task_id") or "").strip()
                            task_getter = getattr(cp, "get_task", None)
                            if task_id and callable(task_getter):
                                task_payload = task_getter(task_id)
                                task = task_payload.get("task") if isinstance(task_payload, dict) else None
                                task = task if isinstance(task, dict) else task_payload
                                result = task.get("result") if isinstance(task, dict) else None
                                if isinstance(result, dict):
                                    fleet_health_report.update(
                                        {
                                            "status": str(result.get("status") or "unknown"),
                                            "severity": str(result.get("severity") or "unknown"),
                                            "health_summary": str(result.get("health_summary") or ""),
                                            "recommended_next_step": str(
                                                result.get("recommended_next_step") or ""
                                            ),
                                        }
                                    )
                                failure_categories = _fleet_health_failure_categories(task)
                                if failure_categories:
                                    fleet_health_report["failed_by_category"] = failure_categories

                operational_quality_schedules = [
                    schedule
                    for schedule in schedules
                    if isinstance(schedule.get("metadata"), dict)
                    and isinstance(schedule["metadata"].get("system_payload_source"), dict)
                    and str(schedule["metadata"]["system_payload_source"].get("type") or "")
                    == _OPERATIONAL_QUALITY_SNAPSHOT_SOURCE
                ]
                latest_operational_quality_schedule = max(
                    operational_quality_schedules,
                    key=lambda schedule: str(schedule.get("updated_at") or schedule.get("created_at") or ""),
                    default=None,
                )
                if latest_operational_quality_schedule is not None:
                    run_getter = getattr(cp, "list_schedule_runs", None)
                    if callable(run_getter):
                        run_payload = run_getter(
                            str(latest_operational_quality_schedule.get("id") or ""),
                            limit=1,
                        )
                        runs = run_payload.get("runs") if isinstance(run_payload, dict) else None
                        latest_run = runs[0] if isinstance(runs, list) and runs else None
                        if isinstance(latest_run, dict):
                            operational_quality_report = {
                                "run_status": str(latest_run.get("status") or "unknown"),
                                "finished_at": str(latest_run.get("finished_at") or ""),
                                "schedule_id": str(latest_operational_quality_schedule.get("id") or ""),
                            }
                            task_id = str(latest_run.get("task_id") or "").strip()
                            task_getter = getattr(cp, "get_task", None)
                            if task_id and callable(task_getter):
                                task_payload = task_getter(task_id)
                                task = task_payload.get("task") if isinstance(task_payload, dict) else None
                                task = task if isinstance(task, dict) else task_payload
                                result = task.get("result") if isinstance(task, dict) else None
                                if isinstance(result, dict):
                                    findings = result.get("findings")
                                    operational_quality_report.update(
                                        {
                                            "status": str(result.get("status") or "unknown")[:64],
                                            "acceptance_result": str(
                                                result.get("acceptance_result") or ""
                                            )[:256],
                                            "recommended_next_step": str(
                                                result.get("recommended_next_step") or ""
                                            )[:500],
                                            "finding_count": len(findings) if isinstance(findings, list) else None,
                                        }
                                    )

            total_workers = len(workers)
            online_workers = sum(1 for w in workers if w.get("status") == "online")
            offline_workers = sum(1 for w in workers if w.get("status") == "offline")
            online_enabled_workers = sum(
                1
                for worker in worker_rows
                if worker.get("status") == "online" and bool(worker.get("enabled", True))
            )
            if not worker_probes_unavailable:
                worker_runtime_attention = sum(
                    1
                    for worker in worker_rows
                    if worker.get("status") == "online"
                    and bool(worker.get("enabled", True))
                    and (
                        not isinstance(worker.get("probe"), dict)
                        or str((worker.get("probe") or {}).get("status") or "").lower() != "ready"
                    )
                )
                worker_runtime_ready = online_enabled_workers - worker_runtime_attention
            active_bots = sum(1 for b in bots if b.get("enabled"))
            queued = sum(1 for t in tasks if t.get("status") == "queued")
            blocked = sum(1 for t in tasks if t.get("status") == "blocked")
            running = sum(1 for t in tasks if t.get("status") == "running")
            completed = sum(1 for t in tasks if t.get("status") == "completed")
            failed = sum(1 for t in tasks if t.get("status") == "failed")
            retried = sum(1 for t in tasks if t.get("status") == "retried")
            cancelled = sum(1 for t in tasks if t.get("status") == "cancelled")

            if active_bots:
                readiness_getter = getattr(cp, "list_bot_readiness", None)
                readiness_payload = readiness_getter() if callable(readiness_getter) else None
                if isinstance(readiness_payload, dict):
                    readiness_by_bot_id = {
                        str(item.get("bot_id") or "").strip(): item
                        for item in readiness_payload.get("readiness") or []
                        if isinstance(item, dict) and str(item.get("bot_id") or "").strip()
                    }
                    enabled_bot_readiness = [
                        readiness_by_bot_id.get(str(bot.get("id") or "").strip())
                        for bot in bots
                        if bot.get("enabled")
                    ]
                else:
                    bot_readiness_unavailable = True
                launch_candidate_ids = {str(bot.get("id") or "").strip() for bot in overview_launch_bots}
                launch_candidate_bots = [
                    bot for bot in bots if str(bot.get("id") or "").strip() in launch_candidate_ids
                ]
                if launch_candidate_bots:
                    key_getter = getattr(cp, "list_keys", None)
                    tooling_status = build_bot_tooling_status(
                        bots=launch_candidate_bots,
                        readiness_payload=readiness_payload if isinstance(readiness_payload, dict) else None,
                        workers=workers,
                        worker_probes_payload=probe_payload if isinstance(probe_payload, dict) else None,
                        api_keys=key_getter() if callable(key_getter) else None,
                    )
                    overview_launch_bots = launchable_bots(
                        bots,
                        surface="overview",
                        blocked_bot_ids=blocked_launch_bot_ids(tooling_status),
                    )

            worker_health = []
            for w in worker_rows[:12]:
                m = w.get("metrics") or {}
                gpu_util = m.get("gpu_utilization") or []
                gpu_avg = (
                    (sum(float(x) for x in gpu_util) / len(gpu_util))
                    if isinstance(gpu_util, list) and gpu_util
                    else 0.0
                )
                worker_health.append(
                    {
                        "id": w.get("id"),
                        "name": w.get("name") or w.get("id"),
                        "status": w.get("status", "offline"),
                        "enabled": bool(w.get("enabled", True)),
                        "load": float(m.get("load") or 0.0),
                        "queue_depth": int(m.get("queue_depth") or 0),
                        "gpu_avg": float(gpu_avg),
                        "runtime_status": (w.get("probe") or {}).get("status"),
                        "runtime_detail": (w.get("probe") or {}).get("detail"),
                    }
                )

            recent_activity = []
            sorted_tasks = sorted(
                tasks,
                key=lambda t: str(t.get("updated_at") or t.get("created_at") or ""),
                reverse=True,
            )
            for t in sorted_tasks[:12]:
                recent_activity.append(
                    {
                        "id": t.get("id"),
                        "status": t.get("status"),
                        "bot_id": t.get("bot_id"),
                        "updated_at": t.get("updated_at") or t.get("created_at") or "",
                    }
                )
        else:
            db = get_db()
            try:
                from dashboard.models import Bot, Task, Worker

                workers = db.query(Worker).all()
                total_workers = db.query(Worker).count()
                online_workers = db.query(Worker).filter(Worker.status == "online").count()
                offline_workers = db.query(Worker).filter(Worker.status == "offline").count()
                active_bots = db.query(Bot).filter(Bot.enabled.is_(True)).count()
                queued = db.query(Task).filter(Task.status == "queued").count()
                blocked = db.query(Task).filter(Task.status == "blocked").count()
                running = db.query(Task).filter(Task.status == "running").count()
                completed = db.query(Task).filter(Task.status == "completed").count()
                failed = db.query(Task).filter(Task.status == "failed").count()
                retried = db.query(Task).filter(Task.status == "retried").count()
                cancelled = db.query(Task).filter(Task.status == "cancelled").count()

                worker_health = []
                for w in workers[:12]:
                    m = w.metrics_as_dict()
                    gpu_util = m.get("gpu_utilization") or []
                    gpu_avg = (
                        (sum(float(x) for x in gpu_util) / len(gpu_util))
                        if isinstance(gpu_util, list) and gpu_util
                        else 0.0
                    )
                    worker_health.append(
                        {
                            "id": w.id,
                            "name": w.name,
                            "status": w.status,
                            "enabled": bool(w.enabled),
                            "load": float(m.get("load") or 0.0),
                            "queue_depth": int(m.get("queue_depth") or 0),
                            "gpu_avg": float(gpu_avg),
                        }
                    )

                task_rows = db.query(Task).order_by(Task.updated_at.desc()).limit(12).all()
                recent_activity = []
                for t in task_rows:
                    recent_activity.append(
                        {
                            "id": t.id,
                            "status": t.status,
                            "bot_id": t.bot_id,
                            "updated_at": t.updated_at.isoformat() if t.updated_at else "",
                        }
                    )
            finally:
                db.close()

        blocked_enabled_bots = sum(
            1
            for readiness in enabled_bot_readiness
            if not isinstance(readiness, dict) or not readiness.get("ready")
        )

        db = get_db()
        try:
            admin_count = db.query(User).filter(User.role == "admin", User.is_active.is_(True)).count()
            user_count = db.query(User).filter(User.is_active.is_(True)).count()
        finally:
            db.close()

        secret_key = (os.environ.get("NEXUSAI_SECRET_KEY", "") or "").strip()
        cp_token = (os.environ.get("CONTROL_PLANE_API_TOKEN", "") or "").strip()
        cp_url = (
            str(getattr(cp, "base_url", "") or "").strip()
            or (os.environ.get("CONTROL_PLANE_URL", "") or "").strip()
        )
        dashboard_secret_ok = bool(secret_key and secret_key != "dev-secret-change-in-production")
        cp_token_ok = bool(cp_token)
        dashboard_cloud_policy = (os.environ.get("NEXUSAI_CLOUD_CONTEXT_POLICY", "") or "").strip().lower()
        worker_cloud_policy = (os.environ.get("NEXUS_WORKER_CLOUD_CONTEXT_POLICY", "") or "").strip().lower()
        safe_cloud_policies = {"block", "redact"}
        cloud_policy_ok = (
            dashboard_cloud_policy in safe_cloud_policies
            and worker_cloud_policy in safe_cloud_policies
        )

        cp_auth_detail = "Control plane API is reachable and authenticated."
        if not cp_health_ok:
            cp_auth_detail = (
                "Control plane health check failed. Verify CONTROL_PLANE_URL and service reachability."
            )
        elif not cp_auth_ok:
            cp_auth_detail = cp.unavailable_reason()

        setup_checklist = [
            {
                "key": "dashboard-session-secret",
                "label": "Dashboard session secret configured",
                "ok": dashboard_secret_ok,
                "required": True,
                "detail": (
                    "NEXUSAI_SECRET_KEY is set."
                    if dashboard_secret_ok
                    else "Set NEXUSAI_SECRET_KEY to a long random value before shared use."
                ),
                "href": url_for("settings.settings_page"),
                "cta": "Review Settings",
            },
            {
                "key": "control-plane-config",
                "label": "Control plane URL and token configured",
                "ok": bool(cp_url and cp_token_ok),
                "required": True,
                "detail": (
                    f"CONTROL_PLANE_URL is {cp_url}."
                    if cp_url and cp_token_ok
                    else "Set CONTROL_PLANE_URL and CONTROL_PLANE_API_TOKEN in the runtime environment."
                ),
                "href": url_for("settings.settings_page"),
                "cta": "Open Settings",
            },
            {
                "key": "control-plane-health-auth",
                "label": "Control plane health and auth",
                "ok": cp_health_ok and cp_auth_ok,
                "required": True,
                "detail": cp_auth_detail,
                "href": url_for("projects.projects_page"),
                "cta": "Open Projects",
            },
            {
                "key": "safe-cloud-context-policy",
                "label": "Safe cloud context policy",
                "ok": cloud_policy_ok,
                "required": True,
                "detail": (
                    f"Dashboard={dashboard_cloud_policy or 'unset'}, worker={worker_cloud_policy or 'unset'}."
                    if cloud_policy_ok
                    else "Set both NEXUSAI_CLOUD_CONTEXT_POLICY and NEXUS_WORKER_CLOUD_CONTEXT_POLICY to block or redact."
                ),
                "href": url_for("settings.settings_page"),
                "cta": "Review Settings",
            },
            {
                "key": "admin-account-ready",
                "label": "Admin account ready",
                "ok": admin_count > 0,
                "required": True,
                "detail": (
                    f"{admin_count} active admin account(s) available."
                    if admin_count > 0
                    else "Complete onboarding or create an admin user."
                ),
                "href": url_for("settings.settings_page"),
                "cta": "Open Settings",
            },
            {
                "key": "worker-registration",
                "label": "Worker registration",
                "ok": total_workers > 0,
                "required": False,
                "detail": (
                    f"{total_workers} worker(s) registered."
                    if total_workers > 0
                    else "Register at least one worker before bot/task UAT."
                ),
                "href": url_for("workers.workers_page"),
                "cta": "Open Workers",
            },
            {
                "key": "bot-configuration",
                "label": "Bot configuration",
                "ok": active_bots > 0,
                "required": False,
                "detail": (
                    f"{active_bots} enabled bot(s) configured."
                    if active_bots > 0
                    else "Create at least one bot with a valid backend chain."
                ),
                "href": url_for("bots.bots_page"),
                "cta": "Open Bots",
            },
            {
                "key": "enabled-bot-readiness",
                "label": "Enabled bot dispatch readiness",
                "ok": active_bots == 0 or (
                    not bot_readiness_unavailable and blocked_enabled_bots == 0
                ),
                "required": False,
                "detail": (
                    "No enabled bots are configured."
                    if active_bots == 0
                    else (
                        f"{active_bots} enabled bot(s) passed dispatch readiness."
                        if not bot_readiness_unavailable and blocked_enabled_bots == 0
                        else (
                            f"{blocked_enabled_bots} enabled bot(s) are blocked by runtime or tool checks."
                            if not bot_readiness_unavailable
                            else "Bot readiness could not be loaded from the control plane."
                        )
                    )
                ),
                "href": url_for("bots.bots_page"),
                "cta": "Review Bots",
            },
            {
                "key": "project-bootstrap",
                "label": "Project bootstrap",
                "ok": len(cp_projects or []) > 0,
                "required": False,
                "detail": (
                    f"{len(cp_projects or [])} project(s) visible from control plane."
                    if cp_projects is not None
                    else "Projects check is blocked until control-plane auth succeeds."
                ),
                "href": url_for("projects.projects_page"),
                "cta": "Open Projects",
            },
            {
                "key": "user-access-validation",
                "label": "User access validation",
                "ok": user_count > 0,
                "required": False,
                "detail": f"{user_count} active user account(s) available.",
                "href": url_for("settings.settings_page"),
                "cta": "Open Settings",
            },
        ]
        setup_required_total = sum(1 for item in setup_checklist if item["required"])
        setup_required_complete = sum(
            1 for item in setup_checklist if item["required"] and item["ok"]
        )
        setup_recommended_total = sum(1 for item in setup_checklist if not item["required"])
        setup_recommended_complete = sum(
            1 for item in setup_checklist if not item["required"] and item["ok"]
        )

        system_alerts = []
        if not cp_available:
            system_alerts.append(
                {
                    "level": "warning",
                    "message": "Control plane is unavailable; overview is using local fallback data.",
                }
            )
        if offline_workers > 0:
            system_alerts.append(
                {"level": "warning", "message": f"{offline_workers} worker(s) are offline."}
            )
        if worker_probes_unavailable:
            system_alerts.append(
                {
                    "level": "warning",
                    "message": "Worker runtime capability evidence could not be loaded from the control plane.",
                }
            )
        elif worker_runtime_attention:
            system_alerts.append(
                {
                    "level": "warning",
                    "message": f"{worker_runtime_attention} online worker(s) require runtime capability attention.",
                }
            )
        if failed > 0:
            system_alerts.append(
                {"level": "error", "message": f"{failed} task(s) are currently in failed state."}
            )
        if bot_readiness_unavailable:
            system_alerts.append(
                {
                    "level": "warning",
                    "message": "Enabled bot readiness could not be verified from the control plane.",
                }
            )
        elif blocked_enabled_bots > 0:
            system_alerts.append(
                {
                    "level": "warning",
                    "message": f"{blocked_enabled_bots} enabled bot(s) are blocked by dispatch readiness checks.",
                }
            )
        if schedules_unavailable:
            system_alerts.append(
                {
                    "level": "warning",
                    "message": "Schedule status could not be loaded from the control plane.",
                }
            )
        elif failed_schedule_runs > 0:
            system_alerts.append(
                {
                    "level": "warning",
                    "message": f"{failed_schedule_runs} schedule(s) have a failed most recent run.",
                }
            )
        if not system_alerts:
            system_alerts.append({"level": "info", "message": "No critical alerts. System is stable."})

        quick_links = [
            {"label": "Open Tasks", "href": url_for("tasks.tasks_page")},
            {"label": "Manage Workers", "href": url_for("workers.workers_page")},
            {"label": "Configure Bots", "href": url_for("bots.bots_page")},
            {"label": "Project Dashboard", "href": url_for("projects.projects_page")},
            {"label": "Chat Workspace", "href": url_for("chat.chat_page")},
            {"label": "Vault Browser", "href": url_for("vault.vault_page")},
        ]

        return render_template(
            "index.html",
            stats={
                "workers_total": total_workers,
                "workers_online": online_workers,
                "workers_offline": offline_workers,
                "worker_runtime_attention": worker_runtime_attention,
                "bots_active": active_bots,
                "bots_blocked": blocked_enabled_bots,
                "schedules_active": active_schedules,
                "schedules_failed": failed_schedule_runs,
                "tasks_queued": queued,
                "tasks_blocked": blocked,
                "tasks_running": running,
                "tasks_completed": completed,
                "tasks_failed": failed,
                "tasks_retried": retried,
                "tasks_cancelled": cancelled,
            },
            worker_health=worker_health,
            worker_runtime_ready=worker_runtime_ready,
            worker_runtime_attention=worker_runtime_attention,
            fleet_runtime_attention_details=fleet_runtime_attention_details,
            worker_probes_unavailable=worker_probes_unavailable,
            active_schedules=active_schedules,
            failed_schedule_runs=failed_schedule_runs,
            schedules_unavailable=schedules_unavailable,
            fleet_health_report=fleet_health_report,
            operational_quality_report=operational_quality_report,
            recent_activity=recent_activity,
            launchable_bots=overview_launch_bots,
            system_alerts=system_alerts,
            quick_links=quick_links,
            setup_checklist=setup_checklist,
            setup_required_total=setup_required_total,
            setup_required_complete=setup_required_complete,
            setup_recommended_total=setup_recommended_total,
            setup_recommended_complete=setup_recommended_complete,
            cp_endpoint_checks=cp_endpoint_checks,
        )

    app.register_blueprint(main_bp)

    @app.before_request
    def _track_request_start():
        g._request_start_ts = time.perf_counter()

    @app.after_request
    def _log_slow_requests(response):
        start = getattr(g, "_request_start_ts", None)
        if start is None:
            return response
        elapsed = time.perf_counter() - start
        if elapsed >= slow_request_threshold:
            app.logger.warning(
                "slow_request method=%s path=%s status=%s elapsed_s=%.3f",
                request.method,
                request.path,
                response.status_code,
                elapsed,
            )
        return response

    @app.before_request
    def enforce_session_inactivity_timeout():
        if request.endpoint == "static":
            return None
        if not current_user.is_authenticated:
            return None

        timeout_minutes = 60
        try:
            timeout_raw = _SM.instance().get("session_timeout_minutes", 60)
            timeout_minutes = int(timeout_raw)
        except Exception:
            timeout_minutes = 60
        timeout_minutes = max(1, timeout_minutes)
        app.permanent_session_lifetime = timedelta(minutes=timeout_minutes)

        now_ts = int(time.time())
        last_ts = int(session.get("last_activity_ts", now_ts))
        if (now_ts - last_ts) > timeout_minutes * 60:
            logout_user()
            session.clear()
            return redirect(url_for("auth.login_get"))

        session.permanent = True
        session["last_activity_ts"] = now_ts
        return None

    @app.get("/health")
    def health():
        return jsonify({"status": "ok"})

    return app


app = create_app()


if __name__ == "__main__":
    app.run(
        host="0.0.0.0",
        port=int(os.environ.get("DASHBOARD_PORT", "5000")),
        debug=False,
    )
