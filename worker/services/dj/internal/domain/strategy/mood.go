package strategy

type Mood string

const (
	MoodNeutral     Mood = "neutral"
	MoodEnergetic   Mood = "energetic"
	MoodMelancholic Mood = "melancholic"
	MoodDark        Mood = "dark"
	MoodDreamy      Mood = "dreamy"
	MoodAggressive  Mood = "aggressive"
	MoodEuphoric    Mood = "euphoric"
	MoodGroovy      Mood = "groovy"
	MoodHypnotic    Mood = "hypnotic"
	MoodIntimate    Mood = "intimate"
)

func AvailableMoods() []Mood {
	return []Mood{
		MoodNeutral,
		MoodEnergetic,
		MoodMelancholic,
		MoodDark,
		MoodDreamy,
		MoodAggressive,
		MoodEuphoric,
		MoodGroovy,
		MoodHypnotic,
		MoodIntimate,
	}
}

func (m Mood) IsValid() bool {
	for _, available := range AvailableMoods() {
		if m == available {
			return true
		}
	}

	return false
}
