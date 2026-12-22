Feature: The repo names files by relative paths
  BaP's repo is public, and so are the GitHub issues a plan is published as. Nothing in
  either says where the repo sits on the machine it was made on: no path under /mnt or
  /media, and no home folder (/home/..., /Users/..., C:\Users\...; a home folder is
  written ~). A file of the repo is named from the repo's top folder
  (docs/plans/kit-sync.md), and a folder beside the repo from there too
  (../bap-from-kit-c510794/CLAUDE.md). Task worktrees and swarm worktrees all sit beside
  the main checkout, so the same relative path works in every one of them.

  The kit-sync plan named its two reference copies by absolute paths. It now names them
  relative to the repo, CLAUDE.md tells whoever writes a plan to do the same, and this
  story fails any test run in which a file of the repo names a folder of the machine.

  Scenario: No file of the repo names a folder of the machine it was made on
    Given the text files of the repo
    Then none of them holds an absolute path to a mounted drive or a home folder

  Scenario: The kit-sync plan names its reference copies relative to the repo
    Given the plan "docs/plans/kit-sync.json"
    Then the files it reads beside the repo are named from "../"
