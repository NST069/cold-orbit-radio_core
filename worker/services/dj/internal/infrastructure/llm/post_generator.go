package llm

import (
	"context"
	"encoding/json"
	"fmt"
	"strings"

	app "cor-dj/internal/application/post"
	domain "cor-dj/internal/domain/post"

	"github.com/google/uuid"
)

type postResponse struct {
	Content string `json:"content"`
}

type PostGenerator struct {
	client *Client
}

func NewPostGenerator(client *Client) *PostGenerator {
	return &PostGenerator{
		client: client,
	}
}

func (g *PostGenerator) Generate(
	ctx context.Context,
	request app.PostRequest,
) (domain.Post, error) {
	input, err := json.Marshal(request)
	if err != nil {
		return domain.Post{}, fmt.Errorf(
			"marshal post context: %w",
			err,
		)
	}

	prompt, err := loadPrompt("post.md")
	if err != nil {
		return domain.Post{}, fmt.Errorf("load post prompt: %w", err)
	}

	personality, err := loadPrompt("personality.md")
	if err != nil {
		return domain.Post{}, fmt.Errorf("load DJ personality: %w", err)
	}

	systemPrompt := personality + "\n\n" + prompt

	content, err := g.client.Complete(
		ctx,
		[]chatMessage{
			{
				Role:    "system",
				Content: systemPrompt,
			},
			{
				Role:    "user",
				Content: string(input),
			},
		},
		0.7,
		800,
	)
	if err != nil {
		return domain.Post{}, fmt.Errorf(
			"generate post with LLM: %w",
			err,
		)
	}

	var generated postResponse
	if err := json.Unmarshal([]byte(content), &generated); err != nil {
		return domain.Post{}, fmt.Errorf(
			"decode generated post: %w",
			err,
		)
	}

	post := domain.Post{
		ID:      uuid.NewString(),
		Type:    domain.TypeMoodChange,
		Kind:    1,
		Content: strings.TrimSpace(generated.Content),
		Tags:    buildTags(request),
	}

	if err := post.Validate(); err != nil {
		return domain.Post{}, fmt.Errorf(
			"validate generated post: %w",
			err,
		)
	}

	return post, nil
}

func buildTags(request app.PostRequest) [][]string {
	tags := make([][]string, 0, 1)

	artist := strings.TrimSpace(request.TrackArtist)
	title := strings.TrimSpace(request.TrackTitle)

	var track string
	switch {
	case artist != "" && title != "":
		track = artist + " - " + title
	case artist != "":
		track = artist
	case title != "":
		track = title
	default:
		return tags
	}

	return append(tags, []string{"track", track})
}

var _ app.PostGenerator = (*PostGenerator)(nil)
