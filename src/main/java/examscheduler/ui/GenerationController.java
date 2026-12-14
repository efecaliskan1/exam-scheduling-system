package examscheduler.ui;

import examscheduler.service.ExamSession;
import examscheduler.service.ScheduleResult;
import examscheduler.service.Scheduler;

import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.concurrent.ExecutionException;

/**
 * S04 - runs Scheduler.generate() on a background worker so the window stays responsive, then
 * handles the ScheduleResult on the Swing event-dispatch thread (FR6, FR18, FR29, NFR7).
 * While it runs, imports, period edits, Generate, the result views and Export are locked.
 */
final class GenerationController {

    /** What the controller needs from the main window. */
    interface Host {
        Component component();

        void setBusy(boolean busy);

        /** Called on the EDT with the result and the elapsed time in milliseconds. */
        void generationFinished(ScheduleResult result, long elapsedMillis);

        void showPeriodSettings();
    }

    private final Host host;
    private final ExamSession session;
    private final Scheduler scheduler;
    private boolean running;

    GenerationController(Host host, ExamSession session, Scheduler scheduler) {
        this.host = host;
        this.session = session;
        this.scheduler = scheduler;
    }

    boolean isRunning() {
        return running;
    }

    void generate() {
        if (running) {
            return; // no duplicate runs
        }
        running = true;
        host.setBusy(true);
        long start = System.nanoTime();
        new SwingWorker<ScheduleResult, Void>() {
            @Override
            protected ScheduleResult doInBackground() {
                return scheduler.generate(session);
            }

            @Override
            protected void done() {
                ScheduleResult result;
                try {
                    result = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    result = ScheduleResult.failure(ScheduleResult.VALIDATION_FAILED);
                } catch (ExecutionException e) {
                    result = ScheduleResult.failure(ScheduleResult.VALIDATION_FAILED);
                }
                running = false;
                host.setBusy(false);
                long elapsed = (System.nanoTime() - start) / 1_000_000;
                host.generationFinished(result, elapsed);
                if (!result.isSuccess()) {
                    handleFailure(result);
                }
            }
        }.execute();
    }

    private void handleFailure(ScheduleResult result) {
        FailureDialog.Choice choice = FailureDialog.show(host.component(), result, session.isReadyToGenerate());
        switch (choice) {
            case EDIT_PERIOD -> host.showPeriodSettings();
            case TRY_AGAIN -> generate();
            default -> { }
        }
    }
}
