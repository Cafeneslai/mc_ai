"""
Minecraft Autonomous AI — Brain Service

Entry point for the FastAPI brain server.
Starts a WebSocket server that communicates with the Paper Plugin
and routes world state through an LLM for autonomous decision making.
"""
import logging
import uvicorn
from fastapi import FastAPI

from config import BRAIN_HOST, BRAIN_PORT
from core.brain_loop import BrainLoop
from ws.server import WebSocketServer

# ── Logging ──────────────────────────────────────────────
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s │ %(name)-15s │ %(levelname)-7s │ %(message)s",
    datefmt="%H:%M:%S",
)
logger = logging.getLogger("brain")

# ── FastAPI App ──────────────────────────────────────────
app = FastAPI(
    title="Minecraft Autonomous AI — Brain",
    description="The thinking engine for the autonomous Minecraft AI",
    version="1.0.0",
)

# ── Initialize Brain ─────────────────────────────────────
brain = BrainLoop()
ws_server = WebSocketServer(app, brain)

# ── Startup / Shutdown ───────────────────────────────────

@app.on_event("startup")
async def startup():
    logger.info("=" * 60)
    logger.info("  Minecraft Autonomous AI — Brain")
    logger.info("=" * 60)
    logger.info(f"  WebSocket: ws://{BRAIN_HOST}:{BRAIN_PORT}/ws")
    logger.info(f"  Health:    http://{BRAIN_HOST}:{BRAIN_PORT}/health")
    logger.info("=" * 60)
    logger.info("Waiting for Minecraft Plugin to connect...")


@app.on_event("shutdown")
async def shutdown():
    await brain.stop()
    logger.info("Brain service shut down")


# ── Run ──────────────────────────────────────────────────
if __name__ == "__main__":
    uvicorn.run(
        "main:app",
        host=BRAIN_HOST,
        port=BRAIN_PORT,
        reload=False,
        log_level="info",
    )
