"""
WebSocket Server — Handles communication between the Paper Plugin and the Brain.

The Plugin connects as a WebSocket client, sends world state updates,
and receives action commands from the Brain.
"""
import json
import logging

from fastapi import FastAPI, WebSocket, WebSocketDisconnect

from core.brain_loop import BrainLoop

logger = logging.getLogger("brain.ws")


class WebSocketServer:
    """WebSocket server that bridges the Minecraft plugin to the AI brain."""

    def __init__(self, app: FastAPI, brain: BrainLoop):
        self.app = app
        self.brain = brain
        self.active_connection: WebSocket | None = None
        self._register_routes()

    def _register_routes(self):
        """Register WebSocket and REST endpoints."""

        @self.app.websocket("/ws")
        async def websocket_endpoint(websocket: WebSocket):
            await websocket.accept()
            self.active_connection = websocket
            logger.info("✓ Minecraft Plugin connected via WebSocket")

            # Start the brain
            await self.brain.start()

            try:
                while True:
                    # Receive world state from plugin
                    raw_data = await websocket.receive_text()
                    data = json.loads(raw_data)

                    msg_type = data.get("type", "world_state")

                    if msg_type == "world_state":
                        # Process through brain
                        response = await self.brain.process_world_state(data)
                        # Send actions back to plugin
                        await websocket.send_json(response)

                    elif msg_type == "action_result":
                        # Plugin reporting back action results
                        logger.info(f"Action result: {data.get('result', 'unknown')}")

                    elif msg_type == "event":
                        # Game event notification
                        event = data.get("event", "unknown")
                        logger.info(f"Game event: {event}")

                    elif msg_type == "ping":
                        await websocket.send_json({"type": "pong"})

                    else:
                        logger.warning(f"Unknown message type: {msg_type}")

            except WebSocketDisconnect:
                logger.info("Minecraft Plugin disconnected")
                self.active_connection = None
                await self.brain.stop()

            except json.JSONDecodeError as e:
                logger.error(f"Invalid JSON from plugin: {e}")

            except Exception as e:
                logger.error(f"WebSocket error: {e}", exc_info=True)
                self.active_connection = None
                await self.brain.stop()

        @self.app.get("/health")
        async def health_check():
            """Health check endpoint."""
            ollama_ok = await self.brain.ollama.check_connection()
            return {
                "status": "ok",
                "brain": self.brain.get_status(),
                "ollama_connected": ollama_ok,
                "plugin_connected": self.active_connection is not None,
            }

        @self.app.get("/status")
        async def brain_status():
            """Detailed brain status."""
            return self.brain.get_status()
