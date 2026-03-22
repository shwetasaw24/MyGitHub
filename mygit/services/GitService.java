package services;

import core.*;
import java.io.File;

public class GitService {

    private RepositoryManager repo = new RepositoryManager();
    private ConfigManager config = new ConfigManager();
    private ObjectStore store = new ObjectStore();
    private IndexManager index = new IndexManager();
    private CommitManager commitManager = new CommitManager();

    public void init() throws Exception {
        repo.init();
    }

    public void config(String name, String email) throws Exception {
        config.setUser(name, email);
    }

    public void add(String path) throws Exception {
        repoCheck();

        File file = new File(path);

        if (!file.exists()) {
            throw new RuntimeException("Path not found: " + path);
        }

        if (file.isDirectory()) {
            addDirectory(file);
        } else {
            addSingleFile(file);
        }
    }

    private void addDirectory(File dir) throws Exception {

        // Ignore .mygit folder
        if (dir.getName().equals(".mygit")) return;

        for (File file : dir.listFiles()) {
            if (file.isDirectory()) {
                addDirectory(file);
            } else {
                addSingleFile(file);
            }
        }
    }

    private void addSingleFile(File file) throws Exception {

        String content = store.readFile(file.getPath());
        String hash = store.hashAndStore(content);

        index.add(file.getPath(), hash);

        System.out.println("Added " + file.getPath().replace("\\", "/"));
    }


    public void commit(String message) throws Exception {
        repoCheck();

        commitManager.commit(message);
    }

    private void repoCheck() {
        if (!repo.isRepoInitialized()) {
            throw new RuntimeException("Not a repository. Run init first.");
        }
    }

    public void log() throws Exception {
        repoCheck();
        commitManager.log();
    }

    public void status() throws Exception {
        repoCheck();
        commitManager.status();
    }

    public void addAll() throws Exception {
        repoCheck();
        commitManager.addAll();
    }

    public void checkout(String commitHash) throws Exception {
        repoCheck();
        commitManager.checkout(commitHash);
    }

    public void createBranch(String name) throws Exception {
        repoCheck();
        commitManager.createBranch(name);
    }

    public void listBranches() {
        commitManager.listBranches();
    }

    public void checkoutBranch(String name) throws Exception {
        repoCheck();
        commitManager.checkoutBranch(name);
    }

    public void merge(String branch) throws Exception {
        repoCheck();
        commitManager.merge(branch);
    }

    public void diff() throws Exception {
        repoCheck();
        commitManager.diff();
    }

    public void stash() throws Exception {
        repoCheck();
        commitManager.stash();
    }

    public void stashPop() throws Exception {
        repoCheck();
        commitManager.stashPop();
    }

    public void reset(String commitHash) throws Exception {
        repoCheck();
        commitManager.reset(commitHash);
    }

    public void push() throws Exception {
        repoCheck();
        commitManager.push();
    }

    public void pull() throws Exception {
        repoCheck();
        commitManager.pull();
    }

}