package nonprofit;

import java.io.IOException;

public final class ReceiptExperimentService {
    private final InfraiClient infrai;

    public ReceiptExperimentService(InfraiClient infrai) { this.infrai = infrai; }

    public ExperimentDecision decide(String flagKey, String userId) throws IOException, InterruptedException {
        String flagEnvelope = infrai.flagValue(flagKey, userId);
        String userEnvelope = infrai.user(userId);
        String cohort = ExperimentAssignment.cohort(userId);
        boolean treatment = "treatment".equals(cohort) && flagEnvelope.contains("true");
        return new ExperimentDecision(userId, cohort, treatment ? "new-receipt" : "incumbent-receipt", userEnvelope);
    }

    public record ExperimentDecision(String userId, String cohort, String receiptPath, String userEnvelope) { }
}
