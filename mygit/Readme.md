mygit/
 ├── Main.java                  # CLI entry (command parser)

 ├── service/
 │     └── GitService.java     # Orchestrates all operations

 ├── core/
 │     ├── RepositoryManager.java   # init + repo validation
 │     ├── ObjectStore.java         # save/read objects
 │     ├── IndexManager.java        # staging area (index)
 │     ├── CommitManager.java       # commit creation + log
 │     └── ConfigManager.java       # user config (name/email)

 ├── utils/
 │     ├── HashUtil.java       # SHA-1 hashing
 │     └── FileUtil.java       # file read/write helpers

 └── models/                   # (optional but clean)
       └── Commit.java         # commit structure (POJO)

Main.java
Parses commands like:
init, config, add, commit, log
Calls GitService
🧩 GitService.java
Central controller (no business logic duplication)
Calls core modules
🧩 RepositoryManager.java
Creates .mygit/
Checks if repo exists
🧩 ConfigManager.java

Stores user:

.mygit/config
Reads user during commit
🧩 ObjectStore.java

Saves objects:

.mygit/objects/<hash>
Reads objects
🧩 IndexManager.java

Manages staging file:

.mygit/index

Format:

filePath hash
🧩 CommitManager.java
Creates commit object
Updates HEAD
Traverses commit history
🧩 HashUtil.java
SHA-1 hashing
🧩 FileUtil.java
Read/write files
Avoid repeating boilerplate