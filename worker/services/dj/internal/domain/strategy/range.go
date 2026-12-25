package strategy

import "fmt"

type Range struct {
	Min float64 `json:"min"`
	Max float64 `json:"max"`
}

func (r Range) Validate() error {
	if r.Min > r.Max {
		return fmt.Errorf("range min cannot exceed max")
	}

	return nil
}
