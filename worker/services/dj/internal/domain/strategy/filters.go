package strategy

type Filters struct {
	BPM                *Range `json:"bpm,omitempty"`
	Danceability       *Range `json:"danceability,omitempty"`
	IntegratedLoudness *Range `json:"integratedLoudness,omitempty"`
	LoudnessRange      *Range `json:"loudnessRange,omitempty"`
	DynamicComplexity  *Range `json:"dynamicComplexity,omitempty"`
	Brightness         *Range `json:"brightness,omitempty"`
	BassRatio          *Range `json:"bassRatio,omitempty"`
	OnsetRate          *Range `json:"onsetRate,omitempty"`
}

func (f Filters) Validate() error {
	ranges := []*Range{
		f.BPM,
		f.Danceability,
		f.IntegratedLoudness,
		f.LoudnessRange,
		f.DynamicComplexity,
		f.Brightness,
		f.BassRatio,
		f.OnsetRate,
	}

	for _, r := range ranges {
		if r == nil {
			continue
		}

		if err := r.Validate(); err != nil {
			return err
		}
	}

	return nil
}
