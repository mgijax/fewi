
package org.jax.mgi.fewi.view;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractTextView extends AbstractReportView {
    private final Logger logger = LoggerFactory.getLogger(AbstractTextView.class);
    private BufferedWriter writer = null;
    private static final String CONTENT_TYPE = "text/plain";

    protected AbstractTextView() {
        super();
        setContentType(CONTENT_TYPE);
    }

    @Override
    protected void renderMergedOutputModel(Map<String, Object> model, HttpServletRequest request, HttpServletResponse response) throws Exception {
        logger.debug("renderMergedOutputModel");
        BufferedWriter out = new BufferedWriter(response.getWriter());
        writer = out;
        try {
            buildTextDocument(model, out, request, response);
            out.flush();
        } finally {
            writer = null;
        }
    }

    protected void writeIfNotNull(String in) throws IOException {
        writer.write(in != null ? in : "");
        writer.write("\t");
    }

    protected void writeIfNotNull(Integer i) throws IOException {
        writeIfNotNull(i != null ? i.toString() : null);
    }

    protected void endLine() throws IOException {
        writer.write("\r\n");
    }

    public void testRenderMergedOutputModel(Map<String, Object> model, HttpServletRequest request, HttpServletResponse response) throws Exception {
    }

    protected abstract void buildTextDocument(Map<String, Object> model, BufferedWriter writer, HttpServletRequest request, HttpServletResponse response) throws Exception;
}
