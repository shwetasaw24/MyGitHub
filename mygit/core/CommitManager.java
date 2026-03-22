package core;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import models.Commit;
import utils.HashUtil;

public class CommitManager {

    private ConfigManager config = new ConfigManager();

    public void commit(String message) throws Exception {

        Map<String, String> user = config.getUser();

        // OLD WAY
        
        // List<String> indexLines = Files.readAllLines(Paths.get(".mygit/index"));
// 
        // List<String> fileHashes = new ArrayList<>();
        // for (String line : indexLines) {
            // fileHashes.add(line.split(" ")[1]);
        // }
        

        // NEW WAY (TREE)
        TreeManager treeManager = new TreeManager();
        String treeHash = treeManager.buildTree();

        String parent = getHEAD();

        Commit commit = new Commit(
                message,
                user.get("name"),
                user.get("email"),
                parent,
                treeHash   // important change
        );

        String data = commit.serialize();
        String hash = HashUtil.sha1(data);

        Files.write(Paths.get(".mygit/objects/" + hash), data.getBytes());
        // Files.write(Paths.get(".mygit/HEAD"), hash.getBytes());
        updateHEAD(hash);

        // clear index
        new FileWriter(".mygit/index").close();

        System.out.println("Committed: " + hash);
    }

    private String getHEAD() throws Exception {

        String headContent = new String(Files.readAllBytes(Paths.get(".mygit/HEAD"))).trim();

        if (headContent.startsWith("ref:")) {
            String refPath = headContent.substring(5);
            File refFile = new File(".mygit/" + refPath);

            if (!refFile.exists() || refFile.length() == 0) return null;

            return new String(Files.readAllBytes(refFile.toPath())).trim();
        } else {
            return headContent; // detached HEAD
        }
    }

    private void updateHEAD(String hash) throws Exception {

        String headContent = new String(Files.readAllBytes(Paths.get(".mygit/HEAD"))).trim();

        if (headContent.startsWith("ref:")) {
            String refPath = headContent.substring(5);
            Files.write(Paths.get(".mygit/" + refPath), hash.getBytes());
        } else {
            Files.write(Paths.get(".mygit/HEAD"), hash.getBytes());
        }
    }

    public void log() throws Exception {

        String current = getHEAD();

        if (current == null) {
            System.out.println("No commits yet.");
            return;
        }

        while (current != null && !current.isEmpty()) {

            File file = new File(".mygit/objects/" + current);

            if (!file.exists()) {
                System.out.println("Corrupted commit: " + current);
                break;
            }

            List<String> lines = Files.readAllLines(file.toPath());
            Commit commit = Commit.deserialize(lines);

            // 🔥 PRINT COMMIT INFO
            System.out.println("=================================");
            System.out.println("commit " + current);
            System.out.println("Author: " + commit.getAuthor() + " <" + commit.getEmail() + ">");
            System.out.println("Message: " + commit.getMessage());
            System.out.println("Time: " + new Date(commit.getTimestamp()));
            System.out.println();

            // 🔥 PRINT TREE CONTENT (FILES)
            printTree(commit.getTree());

            System.out.println("=================================\n");

            current = commit.getParent();
        }
    }

    private void printTree(String treeHash) throws Exception {

        if (treeHash == null) return;

        File treeFile = new File(".mygit/objects/" + treeHash);

        if (!treeFile.exists()) {
            System.out.println("Tree not found: " + treeHash);
            return;
        }

        List<String> lines = Files.readAllLines(treeFile.toPath());

        System.out.println("Files:");

        for (String line : lines) {
            // Format: blob <hash> file.txt
            String[] parts = line.split(" ", 3);

            if (parts.length >= 3) {
                String fileName = parts[2];
                System.out.println("  - " + fileName);
            }
        }
    }


    public void status() throws Exception {

        Map<String, String> indexMap = getIndexMap();
        Map<String, String> lastCommitMap = getLastCommitFiles();

        File currentDir = new File(".");
        List<String> workingFiles = new ArrayList<>();

        collectFiles(currentDir, workingFiles);

        System.out.println("===== STATUS =====\n");

        // Staged files
        System.out.println("Staged files:");
        for (String file : indexMap.keySet()) {
            System.out.println("  + " + file);
        }

        System.out.println();

        // Modified files
        System.out.println("Modified files:");
        for (String file : workingFiles) {

            File f = new File(findRepoRoot(), file);
            if (!f.exists()) continue;

            String content = new String(Files.readAllBytes(f.toPath()));
            String hash = HashUtil.sha1(content);

            if (indexMap.containsKey(file)) {
                if (!hash.equals(indexMap.get(file))) {
                    System.out.println("  * " + file);
                }
            } else if (lastCommitMap.containsKey(file)) {
                if (!hash.equals(lastCommitMap.get(file))) {
                    System.out.println("  * " + file);
                }
            }
        }

        System.out.println();

        // 🔴 Untracked
        System.out.println("Untracked files:");
        for (String file : workingFiles) {
            if (!indexMap.containsKey(file) && !lastCommitMap.containsKey(file)) {
                System.out.println("  - " + file);
            }
        }
    }

    private Map<String, String> getIndexMap() throws Exception {

        Map<String, String> map = new HashMap<>();
    
        List<String> lines = Files.readAllLines(Paths.get(".mygit/index"));
    
        for (String line : lines) {
                String[] parts = line.split(" ",3);
                if (parts.length == 2) {
                    map.put(parts[0], parts[1]);
                }
            }
    
            return map;
    }

    private void collectFiles(File dir, List<String> files) {

        File repoRoot = findRepoRoot();
        File gitDir = new File(findRepoRoot(), ".mygit");

        if (dir == null || !dir.exists()) return;

        // 🔥 BLOCK .mygit using absolute path
        if (dir.getAbsolutePath().startsWith(gitDir.getAbsolutePath())) {
            return;
        }

        File[] list = dir.listFiles();
        if (list == null) return;

        for (File f : list) {

            if (f.getName().equals(".mygit")) continue;

            if (f.isDirectory()) {
                collectFiles(f, files);
            } else {

                String full = f.getAbsolutePath();
                String base = repoRoot.getAbsolutePath();

                if (!full.startsWith(base)) continue;

                String path = full.substring(base.length()).replace("\\", "/");

                if (path.startsWith("/")) path = path.substring(1);

                // 🔥 final protection
                if (path.startsWith(".mygit")) continue;

                files.add(path);
            }
        }
    }

    private Map<String, String> getLastCommitFiles() throws Exception {

        Map<String, String> map = new HashMap<>();

        String head = getHEAD();
        if (head == null) return map;

        List<String> commitLines = Files.readAllLines(Paths.get(".mygit/objects/" + head));
        Commit commit = Commit.deserialize(commitLines);

        String treeHash = commit.getTree();
        if (treeHash == null) return map;

        List<String> treeLines = Files.readAllLines(Paths.get(".mygit/objects/" + treeHash));

        for (String line : treeLines) {
            String[] parts = line.split(" ",3);
            if (parts.length >= 3) {
                map.put(parts[2], parts[1]); // file -> hash
            }
        }

        return map;
    }


    
    public void addAll() throws Exception {
    
        Map<String, String> indexMap = getIndexMap();
        Map<String, String> lastCommitMap = getLastCommitFiles();
    
        File repoRoot = findRepoRoot();   // ✅ FIXED
        List<String> workingFiles = new ArrayList<>();
        collectFiles(repoRoot, workingFiles);
    
        for (String file : workingFiles) {
        
            if (file.startsWith(".mygit")) continue;
    
            File f = new File(repoRoot, file);   // ✅ FIXED
    
            if (!f.exists()) continue;
    
            String content = new String(Files.readAllBytes(f.toPath()));
            String hash = HashUtil.sha1(content);
    
            if (!hash.equals(indexMap.get(file))) {
                writeToIndex(file, hash);
                System.out.println("Added " + file);
            }
        }
    
        // handle deleted
        for (String file : lastCommitMap.keySet()) {
            if (!workingFiles.contains(file)) {
                writeToIndex(file, "DELETED");
                System.out.println("Deleted: " + file);
            }
        }
    }
    private void writeToIndex(String file, String hash) throws Exception {
        FileWriter writer = new FileWriter(".mygit/index", true);
        writer.write(file + " " + hash + "\n");
        writer.close();
    }

    public void checkout(String commitHash) throws Exception {

        File commitFile = new File(".mygit/objects/" + commitHash);

        if (!commitFile.exists()) {
            throw new RuntimeException("Commit not found: " + commitHash);
        }

        // Step 1: Read commit
        List<String> lines = Files.readAllLines(commitFile.toPath());
        Commit commit = Commit.deserialize(lines);

        String treeHash = commit.getTree();

        // Step 2: Clear working directory
        clearWorkingDirectory(new File("."));

        // Step 3: Restore files from tree
        restoreTree(treeHash);

        // Step 4: Update HEAD
        Files.write(Paths.get(".mygit/HEAD"), commitHash.getBytes());

        System.out.println("Checked out commit: " + commitHash);
    }

    private void clearWorkingDirectory(File dir) {

        for (File file : dir.listFiles()) {

            // skip .mygit
            if (file.getName().equals(".mygit")) continue;

            if (file.isDirectory()) {
                clearWorkingDirectory(file);
                file.delete();
            } else {
                file.delete();
            }
        }
    }

    private void restoreTree(String treeHash) throws Exception {

        File treeFile = new File(".mygit/objects/" + treeHash);

        List<String> lines = Files.readAllLines(treeFile.toPath());

        for (String line : lines) {

            // format: blob <hash> file.txt
            String[] parts = line.split(" ",3);

            if (parts.length < 3) continue;

            String hash = parts[1];
            String filePath = parts[2];

            File file = new File(filePath);

            // 🔹 create parent directories if needed
            if(file.getParentFile()!=null){
                file.getParentFile().mkdirs();
            }

            // 🔹 read blob
            File blobFile = new File(".mygit/objects/" + hash);
            byte[] content = Files.readAllBytes(blobFile.toPath());

            // 🔹 write file
            Files.write(file.toPath(), content);
        }
    }

    

    public void createBranch(String name) throws Exception {

        String headCommit = getHEAD();

        if (headCommit == null) {
            throw new RuntimeException("No commits yet");
        }

        File branchFile = new File(".mygit/refs/heads/" + name);

        if (branchFile.exists()) {
            throw new RuntimeException("Branch already exists");
        }

        Files.write(branchFile.toPath(), headCommit.getBytes());

        System.out.println("Branch created: " + name);
    }

    public void listBranches() {

        File dir = new File(".mygit/refs/heads");

        String current = "";

        try {
            String head = new String(Files.readAllBytes(Paths.get(".mygit/HEAD"))).trim();
            if (head.startsWith("ref:")) {
                current = head.substring(head.lastIndexOf("/") + 1);
            }
        } catch (Exception ignored) {}

        for (File f : dir.listFiles()) {
            if (f.getName().equals(current)) {
                System.out.println("* " + f.getName());
            } else {
                System.out.println("  " + f.getName());
            }
        }
    }

    public void checkoutBranch(String name) throws Exception {

        File branchFile = new File(".mygit/refs/heads/" + name);

        if (!branchFile.exists()) {
            throw new RuntimeException("Branch not found");
        }

        String commitHash = new String(Files.readAllBytes(branchFile.toPath())).trim();

        // reuse existing checkout
        checkout(commitHash);

        // update HEAD pointer
        Files.write(Paths.get(".mygit/HEAD"),
                ("ref: refs/heads/" + name).getBytes());

        System.out.println("Switched to branch: " + name);
    }


    public void merge(String branchName) throws Exception {

        File branchFile = new File(".mygit/refs/heads/" + branchName);

        if (!branchFile.exists()) {
            throw new RuntimeException("Branch not found: " + branchName);
        }

        String targetCommit = new String(Files.readAllBytes(branchFile.toPath())).trim();
        String currentCommit = getHEAD();

        if (currentCommit.equals(targetCommit)) {
            System.out.println("Already up to date.");
            return;
        }

        // FAST FORWARD
        if (isAncestor(currentCommit, targetCommit)) {
            updateHEAD(targetCommit);
            checkout(targetCommit);
            System.out.println("Fast-forward merge done.");
            return;
        }

        // 🔥 OTHERWISE → NEED MERGE
        performMerge(currentCommit, targetCommit, branchName);
    }

    private boolean isAncestor(String base, String target) throws Exception {

        String current = target;

        while (current != null && !current.isEmpty()) {

            if (current.equals(base)) return true;

            File file = new File(".mygit/objects/" + current);
            if (!file.exists()) break;

            List<String> lines = Files.readAllLines(file.toPath());
            Commit commit = Commit.deserialize(lines);

            current = commit.getParent();
        }

        return false;
    }

    private void performMerge(String current, String target, String branchName) throws Exception {

            Map<String, String> currentFiles = getFilesFromCommit(current);
            Map<String, String> targetFiles = getFilesFromCommit(target);

            Set<String> allFiles = new HashSet<>();
            allFiles.addAll(currentFiles.keySet());
            allFiles.addAll(targetFiles.keySet());

            boolean conflict = false;

            for (String file : allFiles) {

                String currentHash = currentFiles.get(file);
                String targetHash = targetFiles.get(file);

                // same file → no change
                if (Objects.equals(currentHash, targetHash)) continue;

                String currentContent = readBlob(currentHash);
                String targetContent = readBlob(targetHash);

                // conflict condition
                if (currentHash != null && targetHash != null && !currentHash.equals(targetHash)) {

                    conflict = true;

                    String merged = "<<<<<<< HEAD\n"
                            + currentContent
                            + "\n=======\n"
                            + targetContent
                            + "\n>>>>>>> " + branchName;

                    Files.write(Paths.get(file), merged.getBytes());

                    System.out.println("CONFLICT in " + file);
                } else if (targetHash != null) {
                    // file only in target → add
                    Files.write(Paths.get(file), targetContent.getBytes());
                }
            }

            if (conflict) {
                System.out.println("\nMerge stopped due to conflicts.");
                return;
            }

            // no conflict → create merge commit
            createMergeCommit(current, target, branchName);
        }

        private Map<String, String> getFilesFromCommit(String commitHash) throws Exception {

        Map<String, String> map = new HashMap<>();

        List<String> commitLines = Files.readAllLines(Paths.get(".mygit/objects/" + commitHash));
        Commit commit = Commit.deserialize(commitLines);

        List<String> treeLines = Files.readAllLines(Paths.get(".mygit/objects/" + commit.getTree()));

        for (String line : treeLines) {
            String[] parts = line.split(" ", 3);
            if (parts.length >= 3) {
                map.put(parts[2], parts[1]);
            }
        }

        return map;
    }

    private String readBlob(String hash) throws Exception {
        if (hash == null) return "";
        return new String(Files.readAllBytes(Paths.get(".mygit/objects/" + hash)));
    }

    private void createMergeCommit(String current, String target, String branchName) throws Exception {

        TreeManager treeManager = new TreeManager();
        String treeHash = treeManager.buildTree();

        Map<String, String> user = config.getUser();

        Commit commit = new Commit(
                "Merge branch " + branchName,
                user.get("name"),
                user.get("email"),
                current,
                treeHash
        );

        String data = commit.serialize();
        String hash = HashUtil.sha1(data);

        Files.write(Paths.get(".mygit/objects/" + hash), data.getBytes());
        updateHEAD(hash);

        System.out.println("Merge commit created: " + hash);
    }

    public void diff() throws Exception {

        Map<String, String> lastCommitMap = getLastCommitFiles();

        File currentDir = findRepoRoot();
        List<String> workingFiles = new ArrayList<>();
        collectFiles(currentDir, workingFiles);

        System.out.println("===== DIFF =====\n");

        for (String file : workingFiles) {

            File repoRoot = findRepoRoot();
            File f = new File(repoRoot, file);
            if (!f.exists()) continue;
            if (file.startsWith(".mygit")) continue;

            // System.out.println("DEBUG: " + file);

            String workingContent = new String(Files.readAllBytes(f.toPath()));
            String workingHash = HashUtil.sha1(workingContent);

            String oldHash = lastCommitMap.get(file);

            if (oldHash == null) {
                System.out.println("New file: " + file);
                continue;
            }

            if (!workingHash.equals(oldHash)) {

                String oldContent = readBlob(oldHash);

                System.out.println("diff -- " + file);
                showLineDiff(oldContent, workingContent);
                System.out.println();
            }
        }
    }

    private void showLineDiff(String oldText, String newText) {

        String[] oldLines = oldText.split("\n");
        String[] newLines = newText.split("\n");

        int max = Math.max(oldLines.length, newLines.length);

        for (int i = 0; i < max; i++) {

            String oldLine = i < oldLines.length ? oldLines[i] : "";
            String newLine = i < newLines.length ? newLines[i] : "";

            if (!oldLine.equals(newLine)) {
                if (!oldLine.isEmpty()) {
                    System.out.println("- " + oldLine);
                }
                if (!newLine.isEmpty()) {
                    System.out.println("+ " + newLine);
                }
            }
        }
    }

    private File findRepoRoot() {

        File dir = new File(System.getProperty("user.dir"));

        while (dir != null) {
            File git = new File(dir, ".mygit");
            if (git.exists()) {
                return dir;
            }
            dir = dir.getParentFile();
        }

        throw new RuntimeException("Not inside a mygit repository");
    }

    public void stash() throws Exception {

        File repoRoot = findRepoRoot();

        // 🔹 collect working files
        List<String> files = new ArrayList<>();
        collectFiles(repoRoot, files);

        // 🔹 create tree from working directory
        TreeManager treeManager = new TreeManager();
        String treeHash = treeManager.buildTree();

        Map<String, String> user = config.getUser();

        Commit commit = new Commit(
                "stash",
                user.get("name"),
                user.get("email"),
                null,
                treeHash
        );

        String data = commit.serialize();
        String hash = HashUtil.sha1(data);

        Files.write(Paths.get(".mygit/objects/" + hash), data.getBytes());

        // 🔥 store stash reference
        Files.write(Paths.get(".mygit/stash"), hash.getBytes());

        // 🔥 clear working directory
        clearWorkingDirectory(repoRoot);

        // 🔥 restore last commit state
        String head = getHEAD();
        if (head != null) {
            checkout(head);
        }

        System.out.println("Saved working directory to stash: " + hash);
    }

    public void stashPop() throws Exception {

        File stashFile = new File(".mygit/stash");

        if (!stashFile.exists() || stashFile.length() == 0) {
            System.out.println("No stash found");
            return;
        }

        String stashHash = new String(Files.readAllBytes(stashFile.toPath())).trim();

        // 🔹 read stash commit
        List<String> lines = Files.readAllLines(Paths.get(".mygit/objects/" + stashHash));
        Commit commit = Commit.deserialize(lines);

        String treeHash = commit.getTree();

        // 🔹 restore files
        restoreTree(treeHash);

        // 🔹 clear stash
        new FileWriter(stashFile).close();

        System.out.println("Applied stash: " + stashHash);
    }


    public void reset(String commitHash) throws Exception {
        
        File commitFile = new File(".mygit/objects/" + commitHash);
    
        if (!commitFile.exists()) {
            throw new RuntimeException("Commit not found: " + commitHash);
        }
    
        // 🔹 Step 1: update HEAD (branch pointer)
        updateHEAD(commitHash);
    
        // 🔹 Step 2: clear working directory
        File repoRoot = findRepoRoot();
        clearWorkingDirectory(repoRoot);
    
        // 🔹 Step 3: restore files
        List<String> lines = Files.readAllLines(commitFile.toPath());
        Commit commit = Commit.deserialize(lines);
    
        restoreTree(commit.getTree());
    
        System.out.println("Reset to commit: " + commitHash);
    }

    public void push() throws Exception {

        String remotePath = config.getRemote();
        System.out.println("Remote path: " + remotePath);

        File remote = new File(remotePath + "/.mygit");

        if (!remote.exists()) {
            throw new RuntimeException("Remote repo not found");
        }

        // copy all objects
        File localObjects = new File(".mygit/objects");
        File remoteObjects = new File(remote, "objects");

        for (File f : localObjects.listFiles()) {

            File dest = new File(remoteObjects, f.getName());

            if (!dest.exists()) {
                Files.copy(f.toPath(), dest.toPath());
            }
        }

        // update remote HEAD
        String head = getHEAD();

        Files.write(Paths.get(remotePath + "/.mygit/HEAD"), head.getBytes());

        System.out.println("Pushed to remote");
    }

    public void pull() throws Exception {

        String remotePath = config.getRemote();

        File remote = new File(remotePath + "/.mygit");

        if (!remote.exists()) {
            throw new RuntimeException("Remote repo not found");
        }

        // copy objects
        File remoteObjects = new File(remote, "objects");
        File localObjects = new File(".mygit/objects");

        for (File f : remoteObjects.listFiles()) {

            File dest = new File(localObjects, f.getName());

            if (!dest.exists()) {
                Files.copy(f.toPath(), dest.toPath());
            }
        }

        // update local HEAD
        String remoteHead = new String(
            Files.readAllBytes(Paths.get(remotePath + "/.mygit/HEAD"))
        );

        updateHEAD(remoteHead);

        // restore working directory
        checkout(remoteHead);

        System.out.println("Pulled from remote");
    }


}