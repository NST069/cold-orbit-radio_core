package llm

import (
	"bytes"
	"embed"
	"text/template"
)

//go:embed prompts/*.md prompts/*.tmpl
var promptFiles embed.FS

func loadPrompt(name string) (string, error) {
	content, err := promptFiles.ReadFile("prompts/" + name)
	if err != nil {
		return "", err
	}

	return string(content), nil
}

func renderPrompt(name string, data any) (string, error) {
	content, err := promptFiles.ReadFile("prompts/" + name)
	if err != nil {
		return "", err
	}

	tmpl, err := template.New(name).Option("missingkey=error").Parse(string(content))
	if err != nil {
		return "", err
	}

	var result bytes.Buffer

	if err := tmpl.Execute(&result, data); err != nil {
		return "", err
	}

	return result.String(), nil
}
