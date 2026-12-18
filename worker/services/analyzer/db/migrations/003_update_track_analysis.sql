ALTER TABLE track_analysis
    ADD COLUMN danceability	REAL,
    ADD COLUMN integrated_loudness	REAL,
    ADD COLUMN loudness_range	REAL,
    ADD COLUMN dynamic_complexity	REAL,
    ADD COLUMN brightness	REAL,
    ADD COLUMN bass_ratio	REAL,
    ADD COLUMN onset_rate	REAL;
    