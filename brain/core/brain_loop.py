"""
Brain Loop — The core observe → think → act cycle.

This is the heart of the autonomous AI. It receives world state,
sends it to the LLM for reasoning, and returns actions.
"""
import logging
from collections import deque
from datetime import datetime

from config import MAX_HISTORY
from llm.ollama_client import OllamaClient
from models.actions import AIResponse

logger = logging.getLogger("brain.core")


class BrainLoop:
    """Main AI reasoning loop."""

    def __init__(self):
        self.ollama = OllamaClient()
        self.history: deque = deque(maxlen=MAX_HISTORY)
        self.tick_count = 0
        self.current_goal: str | None = None
        self.is_running = False

        logger.info("BrainLoop initialized")

    async def process_world_state(self, world_state: dict) -> dict:
        """
        Process incoming world state and produce AI actions.

        This is called every time the plugin sends a world state update.

        Args:
            world_state: JSON world state from the Paper Plugin

        Returns:
            JSON response with actions for the plugin to execute
        """
        self.tick_count += 1
        logger.info(f"=== Brain Tick #{self.tick_count} ===")

        # Log key stats
        health = world_state.get("health", "?")
        hunger = world_state.get("hunger", "?")
        pos = world_state.get("position", {})
        pos_str = f"({pos.get('x', '?')}, {pos.get('y', '?')}, {pos.get('z', '?')})"
        logger.info(f"Status: HP={health} Hunger={hunger} Pos={pos_str}")

        # Enrich world state with meta information
        enriched_state = {
            **world_state,
            "tick": self.tick_count,
            "current_goal": self.current_goal,
            "timestamp": datetime.now().isoformat(),
        }

        # Send to LLM for reasoning
        ai_response: AIResponse = await self.ollama.think(
            world_state=enriched_state,
            history=list(self.history),
        )

        # Update current goal
        self.current_goal = ai_response.goal

        # Store in history
        self.history.append({
            "tick": self.tick_count,
            "state": {
                "health": health,
                "hunger": hunger,
                "position": pos,
                "time": world_state.get("time", 0),
                "nearby_entities_count": len(world_state.get("nearby_entities", [])),
                "inventory_count": len(world_state.get("inventory", [])),
            },
            "response": {
                "thought": ai_response.thought,
                "goal": ai_response.goal,
                "actions": [a.tool for a in ai_response.actions],
                "emotion": ai_response.emotion,
            },
        })

        # Convert to dict for JSON serialization
        response = {
            "type": "actions",
            "thought": ai_response.thought,
            "goal": ai_response.goal,
            "priority": ai_response.priority,
            "emotion": ai_response.emotion,
            "actions": [
                {
                    "tool": action.tool,
                    "parameters": action.parameters.model_dump(exclude_none=True),
                }
                for action in ai_response.actions
            ],
        }

        logger.info(f"AI Response: thought='{ai_response.thought[:80]}...' "
                     f"goal='{ai_response.goal}' "
                     f"actions={[a.tool for a in ai_response.actions]}")

        return response

    async def start(self):
        """Start the brain loop."""
        self.is_running = True
        connected = await self.ollama.check_connection()
        if connected:
            logger.info("✓ Brain started — Ollama connection verified")
        else:
            logger.warning("⚠ Brain started but Ollama is not reachable!")

    async def stop(self):
        """Stop the brain loop and cleanup."""
        self.is_running = False
        await self.ollama.close()
        logger.info("Brain stopped")

    def get_status(self) -> dict:
        """Get current brain status."""
        return {
            "is_running": self.is_running,
            "tick_count": self.tick_count,
            "current_goal": self.current_goal,
            "history_size": len(self.history),
        }
