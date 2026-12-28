"""Run with Python 3. Measures local SQLite query + fetch, without Android rendering."""
import re
import sqlite3
import statistics
import time
from pathlib import Path


def measure(connection, sql, label):
    samples = []
    for _ in range(8):
        start = time.perf_counter()
        rows = connection.execute(sql, {"workoutId": "999"}).fetchall()
        samples.append((time.perf_counter() - start) * 1000)
    print(f"{label}  {len(rows)} rows  {statistics.median(samples[1:]):.2f} ms median")
    return rows


def main():
    source = Path(__file__).resolve().parents[1] / "app/src/main/java/com/lydicrest/app/data/AppDatabase.kt"
    query = re.search(r'@Query\("([^"]+)"\)\s+fun observeRecordHistory', source.read_text(encoding="utf8"))
    if query is None:
        raise ValueError("Update the fixture to match the current Room query")
    scoped = query.group(1)
    previous = scoped.split(" AND workouts.startedAtEpochMs")[0] + " ORDER BY logged_sets.completedAtEpochMs DESC"
    db = sqlite3.connect(":memory:")
    db.executescript("""
        CREATE TABLE workouts(id TEXT PRIMARY KEY, startedAtEpochMs INTEGER);
        CREATE TABLE workout_exercises(id TEXT PRIMARY KEY, workoutId TEXT, exerciseIdSnapshot TEXT);
        CREATE INDEX we1 ON workout_exercises(workoutId);
        CREATE INDEX we2 ON workout_exercises(exerciseIdSnapshot);
        CREATE TABLE logged_sets(id TEXT PRIMARY KEY, workoutExerciseId TEXT, completedAtEpochMs INTEGER, reps INTEGER, weight REAL);
        CREATE INDEX s1 ON logged_sets(workoutExerciseId);
    """)
    for w in range(1000):
        db.execute("INSERT INTO workouts VALUES (?,?)", (str(w), w + 1))
        for n in range(6):
            key = str(w * 6 + n)
            db.execute("INSERT INTO workout_exercises VALUES (?,?,?)", (key, str(w), str(int(key) % 60)))
            db.executemany("INSERT INTO logged_sets VALUES (?,?,?,?,?)",
                           [(f"{key}-{j}", key, w + 1, 8, 25) for j in range(4)])
    all_rows = measure(db, previous, "Original")
    filtered = measure(db, scoped, "V1")
    expected = [row for row in all_rows if int(row[-3]) >= 54 and row[-1] < 1000]
    assert len(expected) == 2376 and sorted(filtered) == sorted(expected)
    db.close()


if __name__ == "__main__":
    main()
