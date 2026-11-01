"""
config.py
---------
FastAPI AI Microservice Configuration.
Loads settings from environment variables with sensible defaults.
"""

import os
from typing import List
from dataclasses import dataclass, field


@dataclass
class APISettings:
    environment: str = os.environ.get("ENVIRONMENT", "development")
    host: str = os.environ.get("AI_SERVICE_HOST", "0.0.0.0")
    port: int = int(os.environ.get("AI_SERVICE_PORT", "8000"))
    log_level: str = os.environ.get("LOG_LEVEL", "INFO")

    # Upload Constraints
    max_upload_size_mb: int = int(os.environ.get("MAX_UPLOAD_SIZE_MB", "10"))
    enable_experimental_leaf_track: bool = os.environ.get("ENABLE_EXPERIMENTAL_LEAF_TRACK", "false").lower() in ("true", "1", "yes")
    allowed_mime_types: List[str] = field(default_factory=lambda: [
        "image/jpeg",
        "image/png",
        "image/webp"
    ])
    allowed_extensions: List[str] = field(default_factory=lambda: [
        ".jpg",
        ".jpeg",
        ".png",
        ".webp"
    ])

    # CORS
    cors_origins: List[str] = field(default_factory=lambda: [
        origin.strip()
        for origin in os.environ.get("CORS_ORIGINS", "http://localhost:5173,http://localhost:3000,http://127.0.0.1:5173").split(",")
        if origin.strip()
    ])

    @property
    def max_upload_size_bytes(self) -> int:
        return self.max_upload_size_mb * 1024 * 1024


settings = APISettings()
