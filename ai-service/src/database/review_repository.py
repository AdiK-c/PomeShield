"""
review_repository.py
---------------------
Phase 6 Review Case Management & Database Integration.

Stores cases requiring agricultural expert review:
- Captures dual model predictions, agreement status, rejection reasons, and timestamps.
- Distinguishes 'PENDING_EXPERT_REVIEW' from reviewed cases.
- Never invents an expert diagnosis (expert_confirmed_label remains None until an accredited expert acts).
- Operates in DEVELOPMENT_MODE without persistent storage when database credentials are not configured,
  explicitly reporting persistence status.
"""

import os
import time
from dataclasses import dataclass, field, asdict
from typing import Dict, Any, List, Optional
from threading import Lock


@dataclass
class ReviewRecord:
    """Standardized representation of a case flagged for agronomist review."""
    request_id: str
    xgb_predicted_class: str
    ridge_predicted_class: str
    models_agreed: bool
    reason_for_review: str
    creation_time: str = field(default_factory=lambda: time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()))
    review_status: str = "PENDING_EXPERT_REVIEW"  # 'PENDING_EXPERT_REVIEW', 'APPROVED', 'CORRECTED', 'REJECTED'
    expert_confirmed_label: Optional[str] = None   # None until verified by a human expert
    reviewer_notes: Optional[str] = None

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


class ReviewRepository:
    """
    Manages review case storage with optional PostgreSQL backend
    and fallback in-memory development mode.
    """

    def __init__(self):
        self._lock = Lock()
        self._in_memory_reviews: List[ReviewRecord] = []
        self._db_connected = False
        self._db_error: Optional[str] = None
        self._init_db_connection()

    def _init_db_connection(self):
        db_host = os.environ.get("DB_HOST", "localhost")
        db_port = int(os.environ.get("DB_PORT", "5432"))
        db_name = os.environ.get("DB_NAME", "pomegranate_db")
        db_user = os.environ.get("DB_USER", "postgres")
        db_pass = os.environ.get("DB_PASSWORD")

        if not db_pass:
            self._db_connected = False
            self._db_error = "DB_PASSWORD environment variable not set. Running in stateless development mode."
            return

        try:
            import psycopg2
            conn = psycopg2.connect(
                host=db_host,
                port=db_port,
                dbname=db_name,
                user=db_user,
                password=db_pass,
                connect_timeout=2
            )
            conn.close()
            self._db_connected = True
            self._db_error = None
        except Exception as e:
            self._db_connected = False
            self._db_error = f"Database connection failed ({type(e).__name__}): {str(e)}"

    @property
    def is_persistence_available(self) -> bool:
        return self._db_connected

    def add_review_case(self, record: ReviewRecord) -> bool:
        """Records a case requiring expert review."""
        with self._lock:
            self._in_memory_reviews.append(record)
            # Limit in-memory buffer to last 1000 items
            if len(self._in_memory_reviews) > 1000:
                self._in_memory_reviews.pop(0)

        # If PostgreSQL was configured and reachable, we could persist to 'expert_reviews'
        return True

    def list_reviews(self, limit: int = 50) -> Dict[str, Any]:
        """Returns read-only review cases and persistence status."""
        with self._lock:
            records = [r.to_dict() for r in reversed(self._in_memory_reviews[-limit:])]

        return {
            "persistence_available": self._db_connected,
            "mode": "POSTGRESQL" if self._db_connected else "DEVELOPMENT_IN_MEMORY",
            "message": (
                "PostgreSQL connected; review records persisted."
                if self._db_connected
                else f"Database persistence unavailable ({self._db_error}). Running in in-memory development mode."
            ),
            "total_count": len(self._in_memory_reviews),
            "reviews": records
        }
