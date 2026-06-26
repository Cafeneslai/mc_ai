"""
Minecraft Autonomous AI - Brain Configuration
"""
import os
import yaml
from pathlib import Path


def load_config() -> dict:
    """Load configuration from ai_config.yaml"""
    config_paths = [
        Path(__file__).parent.parent / "config" / "ai_config.yaml",
        Path("/app/config/ai_config.yaml"),  # Docker path
    ]

    for path in config_paths:
        if path.exists():
            with open(path, "r", encoding="utf-8") as f:
                return yaml.safe_load(f)

    # Default configuration
    return {
        "brain": {
            "host": "0.0.0.0",
            "port": 8765,
            "observe_interval": 2.0,
            "max_history": 20,
        },
        "ollama": {
            "base_url": "http://localhost:11434",
            "model": "qwen3:8b",
            "temperature": 0.7,
            "max_tokens": 1024,
            "timeout": 60,
        },
        "personality": {
            "curiosity": 80,
            "patience": 60,
            "aggression": 20,
            "fear": 40,
            "creativity": 70,
            "risk_tolerance": 50,
        },
    }


# Load config on import
CONFIG = load_config()

# Convenience accessors
BRAIN_HOST = os.getenv("BRAIN_HOST", CONFIG["brain"]["host"])
BRAIN_PORT = int(os.getenv("BRAIN_PORT", CONFIG["brain"]["port"]))
MAX_HISTORY = CONFIG["brain"]["max_history"]

OLLAMA_BASE_URL = os.getenv("OLLAMA_BASE_URL", CONFIG["ollama"]["base_url"])
OLLAMA_MODEL = os.getenv("OLLAMA_MODEL", CONFIG["ollama"]["model"])
OLLAMA_TEMPERATURE = CONFIG["ollama"]["temperature"]
OLLAMA_MAX_TOKENS = CONFIG["ollama"]["max_tokens"]
OLLAMA_TIMEOUT = CONFIG["ollama"]["timeout"]

PERSONALITY = CONFIG.get("personality", {})
