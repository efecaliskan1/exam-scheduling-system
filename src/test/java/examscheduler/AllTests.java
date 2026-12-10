package examscheduler;

import java.lang.reflect.Method;

/**
 * Runs every test class. Run from the project root (tests read files from sample-data/).
 * Exit code 0 = all passed, 1 = at least one failure.
 */
public final class AllTests {

    private static final String[] TEST_CLASSES = {
            "examscheduler.domain.DomainTest",
            "examscheduler.service.FileImporterTest",
            "examscheduler.service.ClassroomAssignerTest",
            "examscheduler.service.ConstraintCheckerTest",
            "examscheduler.service.ScheduleBalancerTest",
            "examscheduler.service.SchedulerTest",
            "examscheduler.service.ScheduleViewServiceTest",
            "examscheduler.service.ScheduleExporterTest",
            "examscheduler.EndToEndTest",
    };

    private AllTests() {
    }

    public static void main(String[] args) throws Exception {
        for (String name : TEST_CLASSES) {
            Class<?> type;
            try {
                type = Class.forName(name);
            } catch (ClassNotFoundException e) {
                System.out.println("(skipped, not written yet: " + name + ")");
                continue;
            }
            System.out.println(type.getSimpleName());
            Method run = type.getMethod("run");
            run.invoke(null);
        }
        System.out.println();
        System.out.println(TestSupport.passed() + " passed, " + TestSupport.failures().size() + " failed");
        TestSupport.failures().forEach(f -> System.out.println("FAILED: " + f));
        System.exit(TestSupport.failures().isEmpty() ? 0 : 1);
    }
}
