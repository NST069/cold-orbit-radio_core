package llm

import "embed"

//go:embed prompts/*.md
var promptFiles embed.FS

func loadPrompt(name string) (string, error) {
	content, err := promptFiles.ReadFile("prompts/" + name)
	if err != nil {
		return "", err
	}

	return string(content), nil
}
