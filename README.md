# Simple Telegram Bot

A lightweight Telegram bot service for photography session management. Built with Java and designed to work as part of a microservices ecosystem.

## Overview

This bot delivers automated notifications about photography sessions directly through Telegram. It connects to RabbitMQ to receive session events and forwards them as formatted messages to photographers.

## What it does

- Receives photography session events from RabbitMQ queues
- Formats and sends session notifications via Telegram
- Operates as an independent microservice
- Provides reliable message delivery for session management

## Technology

- Java
- Telegram Bot API  
- RabbitMQ message broker

## Architecture

The bot acts as a message consumer in a microservices architecture, decoupling session management from notification delivery. This allows for flexible scaling and easy integration with other services in your photography workflow system.
