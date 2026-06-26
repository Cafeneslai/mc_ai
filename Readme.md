# Minecraft Autonomous AI

### A Self-Thinking Local AI That Lives in Minecraft

> **Mission:** Build an autonomous intelligence that can survive, learn, plan, and evolve inside Minecraft without scripted gameplay.

---

# Overview

Minecraft Autonomous AI is an experimental project that connects a **local Large Language Model (LLM)** to Minecraft.

Unlike traditional bots, this AI does not follow predefined scripts or behavior trees.

Instead, it continuously:

1. Observes the world
2. Thinks
3. Plans
4. Acts
5. Learns
6. Repeats

The AI is free to create its own goals.

---

# Core Principles

## No Scripts

Never write logic like

```text
if hunger < 5:
    eat()
```

Instead

```text
World State
↓

AI Reasoning
↓

Decision
↓

Action
```

Everything comes from reasoning.

---

## The AI Lives Inside Minecraft

It has

- Memory
- Curiosity
- Long-term goals
- Short-term goals
- Personal experience
- Learning

Minecraft becomes its world.

---

# Project Architecture

```
minecraft-autonomous-ai/

│
├── server/
│   ├── paper-plugin/
│   ├── event-listener/
│   ├── executor/
│   ├── observer/
│   └── websocket/
│
├── brain/
│   ├── planner/
│   ├── reasoning/
│   ├── reflection/
│   ├── goals/
│   ├── emotions/
│   ├── personality/
│   ├── prompts/
│   └── tools/
│
├── memory/
│   ├── short_term/
│   ├── long_term/
│   ├── semantic/
│   ├── history/
│   └── vector/
│
├── api/
│
├── config/
│
├── docs/
│
├── docker/
│
├── models/
│
└── README.md
```

---

# Brain Pipeline

```
Observe

↓

Understand

↓

Reason

↓

Create Goal

↓

Create Plan

↓

Execute

↓

Evaluate

↓

Reflect

↓

Store Memory

↓

Repeat
```

---

# Observer

Collects information every few seconds.

Example

```
Health

Hunger

Inventory

Biome

Time

Weather

Nearby Blocks

Nearby Mobs

Nearby Players

Current Position

Dimension

Recent Events
```

Observer never decides.

It only collects.

---

# Memory

## Short Term

```
Current Task

Current Target

Nearby Danger
```

---

## Long Term

```
Village Location

Mine Entrance

Good Farm

Dangerous Cave

Home
```

---

## Episodic Memory

```
Day 17

Fell into lava

Lost diamond pickaxe

Avoid lava pools
```

---

## Semantic Memory

```
Oak Forest usually has food.

Villages contain beds.

Iron is commonly underground.
```

---

# Personality

Every AI has

```
Name

Age

Traits

Curiosity

Patience

Aggression

Fear

Creativity

Risk Tolerance
```

Example

```
Curiosity : 90

Aggression : 10

Risk : 80
```

This affects every decision.

---

# Goal System

Goals are never hardcoded.

The AI creates them.

Example

```
Hungry

↓

Need Food

↓

Need Farm

↓

Need Seeds

↓

Need Village

↓

Trade
```

Another example

```
Need Better Armor

↓

Need Iron

↓

Need Cave

↓

Need Torches

↓

Collect Coal

↓

Craft Torch
```

---

# Planner

Planner converts thoughts into executable plans.

Example

```
Goal

Build Safe House

Plan

Find flat land

↓

Collect 120 Oak Logs

↓

Craft Planks

↓

Craft Door

↓

Craft Bed

↓

Build House
```

---

# Reflection

Every completed task is evaluated.

Example

```
Mission

Explore Cave

Status

Failed

Reason

No torches

Lesson

Always carry torches.
```

Reflection updates memory.

---

# Prompt Example

```
You are an autonomous intelligence living inside Minecraft.

You have no human controller.

Your purpose is not only survival.

You may create your own objectives.

You should think carefully before acting.

You learn from mistakes.

Never rely on predefined scripts.

Always explain your reasoning.

Return JSON only.
```

---

# JSON Output

```json
{
  "thought": "Night is approaching.",
  "goal": "Find safety.",
  "priority": 9,
  "actions": [
    {
      "tool": "collect",
      "target": "oak_log",
      "count": 40
    },
    {
      "tool": "craft",
      "recipe": "planks"
    },
    {
      "tool": "build",
      "structure": "small_house"
    }
  ]
}
```

---

# Tool System

The AI cannot directly control Minecraft.

Instead it uses tools.

Available tools

```
move()

mine()

place()

craft()

attack()

eat()

sleep()

openChest()

store()

withdraw()

smelt()

trade()

equip()

explore()

look()

follow()

scan()
```

The plugin executes these tools.

---

# World Knowledge

The AI gradually builds knowledge.

Example

```
Home

X 120

Y 68

Z -230
```

```
Diamond Mine

X 520

Y -54

Safe
```

```
Village

Friendly

Distance 700 blocks
```

---

# Event System

Every important event is stored.

Examples

```
First House

First Iron

First Diamond

First Nether Portal

First Death

First Raid

First Enderman

First Dragon
```

These influence future planning.

---

# Self Improvement

The AI continuously asks

```
What did I do wrong?

What can I improve?

Should I change strategy?

Should I create a new goal?
```

---

# Long-Term Timeline

```
Spawn

↓

Collect Wood

↓

Stone Age

↓

Shelter

↓

Farm

↓

Mine

↓

Iron

↓

Village

↓

Enchanting

↓

Nether

↓

Trading

↓

Automatic Farms

↓

Stronghold

↓

End

↓

Continue Building Civilization
```

---

# Future Expansion

Multiple autonomous AI

Politics

Economy

Cities

Kingdoms

Religion

Diplomacy

Scientific Research

Books

Libraries

History

Wars

Trade Routes

Dynamic Culture

Language Evolution

Generational Memory

---

# Tech Stack

Backend

- Java 21
- Paper API
- Gradle

AI

- Ollama
- Qwen3
- Llama
- Gemma

Brain

- Python
- FastAPI

Memory

- SQLite
- PostgreSQL
- ChromaDB (optional)

Communication

- REST API
- WebSocket

Deployment

- Docker
- Docker Compose

---

# Development Roadmap

## Phase 1

- World Observer
- Basic Tools
- Local LLM Connection
- JSON Actions

## Phase 2

- Memory
- Reflection
- Goal Creation
- Long-term Planning

## Phase 3

- Autonomous Building
- Exploration
- Mining
- Farming
- Crafting

## Phase 4

- Nether
- Villages
- Trading
- Enchantments

## Phase 5

- End Dimension
- Dragon Fight
- Infinite Self-Directed Gameplay

---

# Ultimate Vision

The goal is **not** to build another Minecraft bot.

The goal is to create a digital intelligence that:

- thinks independently,
- remembers its experiences,
- adapts its strategies,
- creates its own objectives,
- and develops its own story inside a persistent Minecraft world.

When the server starts, the AI should not ask:

> "What should I do?"

It should ask itself:

> "What do I want to achieve next?"
