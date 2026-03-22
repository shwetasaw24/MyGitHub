package models;

import java.util.*;

public class Commit {

    private String message;
    private String author;
    private String email;
    private String parent;
    private long timestamp;

    // NEW
    private String tree;

    // OLD (commented)
    // private List<String> files;

    public Commit() {}

    public Commit(String message, String author, String email, String parent, String tree) {
        this.message = message;
        this.author = author;
        this.email = email;
        this.parent = parent;
        this.tree = tree;
        this.timestamp = System.currentTimeMillis();
    }

    // GETTERS / SETTERS

    public String getMessage() { return message; }
    public String getAuthor() { return author; }
    public String getEmail() { return email; }
    public String getParent() { return parent; }
    public long getTimestamp() { return timestamp; }
    public String getTree() { return tree; }

    public void setMessage(String message) { this.message = message; }
    public void setAuthor(String author) { this.author = author; }
    public void setEmail(String email) { this.email = email; }
    public void setParent(String parent) { this.parent = parent; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public void setTree(String tree) { this.tree = tree; }

    // SERIALIZE

    public String serialize() {
        StringBuilder sb = new StringBuilder();

        sb.append("message=").append(message).append("\n");
        sb.append("author=").append(author).append("\n");
        sb.append("email=").append(email).append("\n");
        sb.append("parent=").append(parent == null ? "null" : parent).append("\n");

        
        sb.append("tree=").append(tree).append("\n");

        //  OLD
        // sb.append("files=").append(String.join(",", files)).append("\n");

        sb.append("timestamp=").append(timestamp).append("\n");

        return sb.toString();
    }

    // DESERIALIZE

    public static Commit deserialize(List<String> lines) {
        Commit commit = new Commit();

        for (String line : lines) {
            String[] parts = line.split("=", 2);
            if (parts.length < 2) continue;

            String key = parts[0];
            String value = parts[1];

            switch (key) {
                case "message": commit.setMessage(value); break;
                case "author": commit.setAuthor(value); break;
                case "email": commit.setEmail(value); break;
                case "parent": commit.setParent(value.equals("null") ? null : value); break;
                case "tree": commit.setTree(value); break; // NEW
                case "timestamp": commit.setTimestamp(Long.parseLong(value)); break;
            }
        }

        return commit;
    }
}