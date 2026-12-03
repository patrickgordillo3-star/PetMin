"""Validate the real migration SQL with SQLite, including the retirement of measurement columns and legacy records.

This complements (and does not replace) Android Room instrumentation tests.
"""
from pathlib import Path
import re
import sqlite3

root = Path(__file__).resolve().parents[2]
source = (root / 'app/src/main/java/com/tecsup/petmin/data/PetMinDatabase.kt').read_text(encoding='utf-8')
db = sqlite3.connect(':memory:')
db.execute('CREATE TABLE pet_profile (id INTEGER NOT NULL PRIMARY KEY, name TEXT NOT NULL, species TEXT NOT NULL, ageYears INTEGER)')
db.execute('CREATE TABLE feeding_schedules (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, timeMinutes INTEGER NOT NULL, amountGrams INTEGER NOT NULL)')
db.execute('INSERT INTO feeding_schedules VALUES (1, 720, 40)')
for version in range(1, 9):
    block = source.split(f'val MIGRATION_{version}_{version + 1}:', 1)[1]
    block = block.split('\n        val MIGRATION_', 1)[0].split('\n        @Volatile', 1)[0]
    statements = re.findall(r'db\.execSQL\(\s*"([^"\n]+)"\s*\)', block)
    assert statements, f'No SQL found for migration {version}'
    for sql in statements:
        db.execute(sql)
    if version == 3:
        db.execute("INSERT INTO feeding_occurrences VALUES ('legacy', 1, 1000, 40, 'SERVO_REQUESTED', 'COMPLETED', 5, 5, 2000, 10, 2000)")

assert db.execute('SELECT amountGrams, portionLevel, notificationLeadMinutes FROM feeding_schedules WHERE id=1').fetchone() == (40, None, 30)
assert db.execute("SELECT amountGrams, portionLevel, feedingStatus, pointsAwarded FROM feeding_occurrences WHERE occurrenceId='legacy'").fetchone() == (40, None, 'SERVO_REQUESTED', 10)
db.execute('INSERT INTO feeding_schedules (timeMinutes, amountGrams, portionLevel) VALUES (800, NULL, 55)')
db.execute("INSERT INTO feeding_occurrences VALUES ('visual', 2, 3000, NULL, 'PLANNED', 'PENDING', 5, 0, NULL, 0, 3000, 55, NULL)")
assert db.execute('SELECT amountGrams, portionLevel FROM feeding_schedules WHERE id=2').fetchone() == (None, 55)
assert db.execute("SELECT amountGrams, portionLevel FROM feeding_occurrences WHERE occurrenceId='visual'").fetchone() == (None, 55)
# Upgrade a populated v9 database without deriving a portion from old measurements.
db.execute("UPDATE feeding_occurrences SET questionsSnapshot='legacy-snapshot' WHERE occurrenceId='legacy'")
db.execute('INSERT INTO feeding_schedules (id,timeMinutes,portionLevel) VALUES (3,900,101)')
db.execute('INSERT INTO feeding_schedules (id,timeMinutes,portionLevel) VALUES (999,900,50)')
db.execute('DELETE FROM feeding_schedules WHERE id=999')
block = source.split('val MIGRATION_9_10:', 1)[1].split('private val instances', 1)[0]
final_sql = re.findall(r'db\.execSQL\(\s*"([^"\n]+)"\s*\)', block)
assert final_sql
for sql in final_sql:
    db.execute(sql)
for table in ('feeding_schedules', 'feeding_occurrences'):
    assert 'amountGrams' not in [row[1] for row in db.execute(f'PRAGMA table_info({table})')]
assert db.execute('SELECT portionLevel,isActive FROM feeding_schedules WHERE id=1').fetchone() == (None,0)
assert db.execute('SELECT portionLevel,isActive FROM feeding_schedules WHERE id=2').fetchone() == (55,1)
assert db.execute('SELECT portionLevel,isActive FROM feeding_schedules WHERE id=3').fetchone() == (None,0)
assert db.execute("SELECT feedingStatus,pointsAwarded,questionsSnapshot FROM feeding_occurrences WHERE occurrenceId='legacy'").fetchone() == ('SERVO_REQUESTED',10,'legacy-snapshot')
assert db.execute('INSERT INTO feeding_schedules (timeMinutes,portionLevel) VALUES (900,42)').lastrowid > 999
# An empty database must upgrade too, retaining the monotonically increasing ID.
empty = sqlite3.connect(':memory:')
for table in ('feeding_schedules','feeding_occurrences'):
    old_sql = source.split('val MIGRATION_7_8:',1)[1].split('val MIGRATION_8_9:',1)[0]
    create = next(sql for sql in re.findall(r'db\.execSQL\("([^"\n]+)"\)',old_sql) if sql.startswith('CREATE TABLE `'+table+'_v8`'))
    empty.execute(create.replace(table+'_v8',table))
empty.execute('ALTER TABLE feeding_occurrences ADD COLUMN questionsSnapshot TEXT')
empty.execute('INSERT INTO feeding_schedules (id,timeMinutes) VALUES (999,600)')
empty.execute('DELETE FROM feeding_schedules')
for sql in final_sql: empty.execute(sql)
assert empty.execute('INSERT INTO feeding_schedules (timeMinutes,portionLevel) VALUES (600,25)').lastrowid > 999
assert empty.execute('PRAGMA integrity_check').fetchone() == ('ok',)
try:
    db.execute("INSERT INTO feeding_occurrences SELECT 'duplicate', scheduleId, scheduledAtEpochMillis, feedingStatus, missionStatus, questionCount, correctAnswers, completedAtEpochMillis, pointsAwarded, updatedAtEpochMillis, portionLevel, questionsSnapshot FROM feeding_occurrences WHERE occurrenceId='visual'")
    raise AssertionError('Unique occurrence index was not preserved')
except sqlite3.IntegrityError:
    pass
assert db.execute("SELECT questionsSnapshot FROM feeding_occurrences WHERE occurrenceId='legacy'").fetchone() == ('legacy-snapshot',)
# Exercise the actual conditional DAO statements against SQLite rather than a fake DAO.
dao = (root / 'app/src/main/java/com/tecsup/petmin/data/FeedingOccurrenceDao.kt').read_text(encoding='utf-8')
queries = re.findall(r'@Query\("([^"\n]+)"\)\s*suspend fun (\w+)', dao)
sql_by_method = {method: sql for sql, method in queries}
def update(method, **values):
    return db.execute(sql_by_method[method], values).rowcount
assert update('startIfPending', id='visual', now=3001) == 1
assert update('startIfPending', id='visual', now=3002) == 0
assert update('replaceQuestions', id='visual', expected=None, snapshot='snapshot-a', now=3003) == 1
assert update('recordCorrectAnswer', occurrenceId='visual', correctAnswers=2, updatedAt=3004) == 1
assert update('recordCorrectAnswer', occurrenceId='visual', correctAnswers=1, updatedAt=3005) == 0
assert update('replaceQuestions', id='visual', expected=None, snapshot='racing-snapshot', now=3006) == 0
assert db.execute("SELECT questionsSnapshot, correctAnswers FROM feeding_occurrences WHERE occurrenceId='visual'").fetchone() == ('snapshot-a', 2)
assert update('completeMission', occurrenceId='visual', correctAnswers=5, completedAt=3007, points=10) == 1
assert update('completeMission', occurrenceId='visual', correctAnswers=5, completedAt=3008, points=20) == 0
assert update('replaceQuestions', id='visual', expected='snapshot-a', snapshot='reset-completed', now=3009) == 0
assert update('recordCorrectAnswer', occurrenceId='visual', correctAnswers=6, updatedAt=3010) == 0
assert db.execute("SELECT pointsAwarded, questionsSnapshot FROM feeding_occurrences WHERE occurrenceId='visual'").fetchone() == (10, 'snapshot-a')
assert db.execute('PRAGMA integrity_check').fetchone() == ('ok',)
generated = root / 'app/build/generated/ksp/debug/kotlin/com/tecsup/petmin/data/PetMinDatabase_Impl.kt'
if generated.exists() and "--skip-room-schema" not in __import__("sys").argv:
    room_db = sqlite3.connect(':memory:')
    for sql in re.findall(r'connection\.execSQL\("([^"\n]+)"\)', generated.read_text(encoding='utf-8')):
        if sql.startswith('CREATE TABLE IF NOT EXISTS `feeding_'):
            room_db.execute(sql)
    for table in ('feeding_schedules', 'feeding_occurrences'):
        expected = room_db.execute(f'PRAGMA table_info({table})').fetchall()
        assert expected, f'Could not extract Room-generated schema for {table}'
        assert db.execute(f'PRAGMA table_info({table})').fetchall() == expected, f'Migration differs from generated Room schema: {table}'
print('PASS: migrations 1-10 remove retired columns, preserve IDs, visual portions and history; actual DAO SQL preserves question snapshots, monotonic progress and single point awards.')
