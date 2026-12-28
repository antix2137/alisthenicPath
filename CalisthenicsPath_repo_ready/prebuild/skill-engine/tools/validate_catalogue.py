import json
from collections import Counter
from pathlib import Path

path = Path(__file__).resolve().parents[1] / "catalogue.json"
data = json.loads(path.read_text(encoding="utf-8"))
skills = data["skills"]
ids = [item["id"] for item in skills]
assert len(skills) == 125, f"Expected 125 skills, got {len(skills)}"
assert len(ids) == len(set(ids)), "Duplicate skill IDs"
counts = Counter(item["category"] for item in skills)
assert counts == {"PUSH": 33, "PULL": 33, "CORE": 30, "LEGS": 29}, counts
known = set(ids)
for item in skills:
    assert item["prerequisites"] is not None
    groups = item.get("prerequisite_groups", [])
    assert all(group for group in groups), f"{item['id']} has an empty prerequisite group"
    flattened = list(dict.fromkeys(parent for group in groups for parent in group))
    assert set(flattened) == set(item["prerequisites"]), f"{item['id']} flat prerequisites do not match groups"
    missing = set(flattened) - known
    assert not missing, f"{item['id']} has missing prerequisites: {missing}"
    assert item["target"] > 0
    assert item["mastery_thresholds"] == {"PRACTICED": 0.5, "ADVANCED": 0.75, "MASTERED": 1.0}
    assert item["auto_workout_eligible"] == (item["difficulty"].lower() in ("beginner", "intermediate"))

# A prerequisite group is AND; multiple groups are OR. Cycle detection uses all edges.
graph = {item["id"]: item["prerequisites"] for item in skills}
visiting, visited = set(), set()
def visit(node):
    if node in visiting:
        raise AssertionError(f"Prerequisite cycle detected at {node}")
    if node in visited:
        return
    visiting.add(node)
    for parent in graph[node]:
        visit(parent)
    visiting.remove(node)
    visited.add(node)
for node in graph:
    visit(node)

# Ensure every node is reachable from a root if all prerequisites are eventually mastered.
reachable = {item["id"] for item in skills if not item.get("prerequisite_groups")}
changed = True
while changed:
    changed = False
    for item in skills:
        if item["id"] not in reachable and any(set(group).issubset(reachable) for group in item.get("prerequisite_groups", [])):
            reachable.add(item["id"])
            changed = True
assert reachable == known, f"Unreachable skills: {sorted(known - reachable)}"

branching_nodes = sum(len(item.get("prerequisite_groups", [])) > 1 for item in skills)
print(f"Catalogue OK: {len(skills)} skills; distribution {dict(counts)}; {branching_nodes} nodes have OR branches; all reachable; no missing links or cycles.")
