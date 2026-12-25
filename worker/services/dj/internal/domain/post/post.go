package post

import (
	"fmt"
	"strings"
)

type Type string

const (
	TypeMoodChange Type = "MOOD_CHANGE"
)

type Post struct {
	ID      string     `json:"postId"`
	Type    Type       `json:"type"`
	Kind    int        `json:"kind"`
	Content string     `json:"content"`
	Tags    [][]string `json:"tags"`
}

func (p Post) Validate() error {
	if strings.TrimSpace(p.ID) == "" {
		return fmt.Errorf("post ID is required")
	}

	if p.Type != TypeMoodChange {
		return fmt.Errorf("unsupported post type: %s", p.Type)
	}

	if strings.TrimSpace(p.Content) == "" {
		return fmt.Errorf("post content is required")
	}

	return nil
}
