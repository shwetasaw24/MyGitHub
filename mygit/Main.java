import services.GitService;

public class Main {
    public static void main(String[] args) {

        if (args.length == 0) {
            System.out.println("No command provided");
            return;
        }

        GitService git = new GitService();
        String command = args[0];

        try {
            switch (command) {
                case "init":
                    git.init();
                    break;

                case "config":
                    if (args.length < 3) {
                        System.out.println("Usage: mygit config <name> <email>");
                        return;
                    }
                    git.config(args[1], args[2]);
                    break;

                case "add":
                    if (args[1].equals("-A")) {
                        git.addAll();
                    } else {
                        git.add(args[1]);
                    }
                    break;

                case "commit":
                    git.commit(args[1]);
                    break;

                case "log":
                    git.log();
                    break;

                case "status":
                    git.status();
                    break;

                    case "branch":
                        if (args.length == 1) {
                            git.listBranches();
                        } else {
                            git.createBranch(args[1]);
                        }
                        break;

                    case "checkout":
                        if (args.length > 1 && args[1].length() < 40) {
                            git.checkoutBranch(args[1]); // branch
                        } else {
                            git.checkout(args[1]); // commit
                        }
                        break;

                    case "merge":
                        git.merge(args[1]);
                        break;

                    case "diff":
                        git.diff();
                        break;

                    case "stash":
                        git.stash();
                        break;

                    case "stash-pop":
                        git.stashPop();
                        break;
                    
                    case "reset":
                        if (args.length < 2) {
                            System.out.println("Usage: mygit reset <commitHash>");
                            return;
                        }
                        git.reset(args[1]);
                        break;

                    case "push":
                        git.push();
                        break;
                    
                    case "pull":
                        git.pull();
                        break;
                        
                default:
                    System.out.println("Unknown command");
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}