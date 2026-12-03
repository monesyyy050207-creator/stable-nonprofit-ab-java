package nonprofit;

public final class ExperimentAssignmentTest {
    public static void main(String[] args) {
        String first = ExperimentAssignment.cohort("donor-100");
        String second = ExperimentAssignment.cohort("donor-100");
        if (!first.equals(second)) throw new AssertionError("the same donor changed cohort");
        if (!first.equals("control") && !first.equals("treatment")) throw new AssertionError("unknown cohort");
        System.out.println("PASS donor-100 remains in " + first);
    }
}
