
package org.jax.mgi.fewi.view;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.servlet.view.AbstractView;

/**
 * Super class for our report views.
 * Contains configuration and logging methods.
 */
public class AbstractReportView extends AbstractView {
    protected long logFrequencySeconds = 1;
    protected long timeoutSeconds = 1800;
    private static final long SECOND_TO_NANO = 1000000000L;
    private Long timeoutPeriod = null;
    private Long loggingPeriod = null;
    private final String simpleClassName;

    public AbstractReportView() {
        super();
        simpleClassName = getClass().getSimpleName();
    }

    @Override
    protected void renderMergedOutputModel(Map<String, Object> model,
            HttpServletRequest request, HttpServletResponse response) throws Exception {
        // To be overridden by subclasses.
    }

    protected void startTimeoutPeriod() {
        timeoutPeriod = System.nanoTime();
    }

    protected void checkProgress() throws Exception {
        checkProgress(-1);
    }

    protected void checkProgress(int linesProcessed) throws Exception {
        if (loggingPeriod == null) {
            loggingPeriod = System.nanoTime();
        } else if ((System.nanoTime() - loggingPeriod) > (logFrequencySeconds * SECOND_TO_NANO)) {
            loggingPeriod = System.nanoTime();
            logger.info("processed " + linesProcessed + " lines of " + simpleClassName + " report");
        }
        if (timeoutPeriod != null &&
                (System.nanoTime() - timeoutPeriod) > (timeoutSeconds * SECOND_TO_NANO)) {
            throw new TimeOutException("Exceeded time out value of " + timeoutSeconds
                    + " seconds. Failed to generate " + simpleClassName + " report.");
        }
    }

    @SuppressWarnings("serial")
    protected class TimeOutException extends Exception {
        public TimeOutException(String message) {
            super(message);
        }
    }

    protected static final String getCurrentDate() {
        Date date = new Date();
        DateFormat df = new SimpleDateFormat("yyyyMMdd_HHmmss");
        return df.format(date);
    }

    protected final String formatStrings(List<String> lst) {
        if (lst == null) return "";
        return String.join("|", lst);
    }
}
