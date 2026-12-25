package redisstreams

import (
	"context"
	"fmt"
)

type EventHandler func(context.Context, StreamEvent) error

type Router struct {
	handlers map[string]EventHandler
}

func NewRouter() *Router {
	return &Router{
		handlers: make(map[string]EventHandler),
	}
}

func (r *Router) Register(
	eventType string,
	handler EventHandler,
) error {
	if eventType == "" {
		return fmt.Errorf("event type must not be empty")
	}

	if handler == nil {
		return fmt.Errorf("event handler must not be nil")
	}

	if _, exists := r.handlers[eventType]; exists {
		return fmt.Errorf("handler already registered for event type %s", eventType)
	}

	r.handlers[eventType] = handler

	return nil
}

func (r *Router) Handle(
	ctx context.Context,
	event StreamEvent,
) error {
	handler, exists := r.handlers[event.Type]
	if !exists {
		return fmt.Errorf("%w: unsupported event type: %s", ErrInvalidEvent, event.Type)
	}
	return handler(ctx, event)
}
