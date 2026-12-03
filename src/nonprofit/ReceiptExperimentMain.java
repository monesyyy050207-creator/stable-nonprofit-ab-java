package nonprofit;

public final class ReceiptExperimentMain {
    private ReceiptExperimentMain() { }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("usage: ReceiptExperimentMain <flag-key> <user-id>");
        ReceiptExperimentService.ExperimentDecision decision =
                new ReceiptExperimentService(new InfraiClient()).decide(args[0], args[1]);
        System.out.println("user=" + decision.userId() + " cohort=" + decision.cohort() + " receipt=" + decision.receiptPath());
    }
}
