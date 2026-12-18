# Give the old pr.json a type

`PRs/claude/hopeful-noether-vfov3r/pr.json` was written before `type` became a required field of `pr.json`. Add `"type": "llm"` to it, or delete the directory `PRs/claude/hopeful-noether-vfov3r/` if the paper trail of that merged PR is not wanted. Nothing reads it any more, since its PR is merged, but a file without a type is invalid by the rules of ci-workflows (`docs/pr-description.md`).
