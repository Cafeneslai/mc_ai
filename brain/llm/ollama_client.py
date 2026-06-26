"""
Ollama LLM Client — Connects to local Ollama server for AI reasoning.

Uses Ollama's structured output (JSON Schema) to enforce valid action responses.
"""
import json
import logging

import httpx

from config import OLLAMA_BASE_URL, OLLAMA_MODEL, OLLAMA_TEMPERATURE, OLLAMA_MAX_TOKENS, OLLAMA_TIMEOUT
from models.actions import AI_RESPONSE_SCHEMA, AIResponse
from llm.prompts import SYSTEM_PROMPT

logger = logging.getLogger("brain.llm")


class OllamaClient:
    """Client for the local Ollama LLM server."""

    def __init__(self):
        self.base_url = OLLAMA_BASE_URL
        self.model = OLLAMA_MODEL
        self.client = httpx.AsyncClient(timeout=OLLAMA_TIMEOUT)
        logger.info(f"OllamaClient initialized: model={self.model}, url={self.base_url}")

    async def think(self, world_state: dict, history: list[dict] | None = None) -> AIResponse:
        """
        Send world state to LLM and get reasoned actions back.

        Args:
            world_state: Current world state from the Minecraft plugin
            history: Recent action history for context

        Returns:
            AIResponse with thought, goal, and actions
        """
        # Build messages
        messages = [{"role": "system", "content": SYSTEM_PROMPT}]

        # Add recent history for context (last 5 entries)
        if history:
            for entry in history[-5:]:
                messages.append({
                    "role": "user",
                    "content": f"[Previous State]\n{json.dumps(entry.get('state', {}), indent=2)}",
                })
                messages.append({
                    "role": "assistant",
                    "content": json.dumps(entry.get("response", {})),
                })

        # Current world state
        messages.append({
            "role": "user",
            "content": f"[Current World State]\n{json.dumps(world_state, indent=2)}\n\nAnalyze the situation and decide your next actions.",
        })

        try:
            response = await self.client.post(
                f"{self.base_url}/api/chat",
                json={
                    "model": self.model,
                    "messages": messages,
                    "format": AI_RESPONSE_SCHEMA,
                    "stream": False,
                    "options": {
                        "temperature": OLLAMA_TEMPERATURE,
                        "num_predict": OLLAMA_MAX_TOKENS,
                    },
                },
            )
            response.raise_for_status()

            data = response.json()
            content = data.get("message", {}).get("content", "{}")

            logger.info(f"LLM raw response: {content[:200]}...")

            # Parse and validate
            parsed = json.loads(content)
            ai_response = AIResponse(**parsed)

            logger.info(f"AI thinks: {ai_response.thought[:100]}")
            logger.info(f"AI goal: {ai_response.goal}")
            logger.info(f"AI actions: {[a.tool for a in ai_response.actions]}")

            return ai_response

        except httpx.HTTPStatusError as e:
            logger.error(f"Ollama API error: {e.response.status_code} - {e.response.text}")
            return self._fallback_response("Ollama API error — waiting")

        except json.JSONDecodeError as e:
            logger.error(f"Failed to parse LLM response as JSON: {e}")
            return self._fallback_response("Could not parse response — waiting")

        except Exception as e:
            logger.error(f"Unexpected error in LLM call: {e}")
            return self._fallback_response("Error occurred — staying cautious")

    def _fallback_response(self, thought: str) -> AIResponse:
        """Return a safe fallback response when LLM fails."""
        return AIResponse(
            thought=thought,
            goal="Wait and observe",
            priority=3,
            actions=[],
            emotion="cautious",
        )

    async def check_connection(self) -> bool:
        """Check if Ollama server is reachable."""
        try:
            response = await self.client.get(f"{self.base_url}/api/tags")
            return response.status_code == 200
        except Exception:
            return False

    async def close(self):
        """Close the HTTP client."""
        await self.client.aclose()
