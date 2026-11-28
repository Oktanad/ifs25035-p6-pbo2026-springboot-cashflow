package org.delcom.ifs25035springbootcashflow.framework.view;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import com.vaadin.flow.server.communication.IndexHtmlResponse;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

/**
 * Melengkapi HTML awal sebelum Vaadin selesai memuat: bahasa, judul,
 * landmark main, dan heading level satu. Tampilan sementara ini dihapus
 * begitu halaman aplikasi muncul, supaya main tidak ganda.
 */
@Component
public class IndexPageInitListener implements VaadinServiceInitListener {

    private static final String SHELL = """
            <main id="app-shell" style="position:fixed;inset:0;z-index:1;display:flex;\
            flex-direction:column;align-items:center;justify-content:center;\
            background:#FFFFFF;color:#111827;font-family:system-ui,sans-serif;\
            pointer-events:none">
              <h1 style="margin:0;font-size:1.5rem">Cashflow</h1>
              <p style="color:#374151">Memuat aplikasi...</p>
            </main>
            <script>
              (function () {
                var shell = document.getElementById('app-shell');
                var observer = new MutationObserver(removeWhenReady);
                function removeWhenReady() {
                  if (document.querySelector('main:not(#app-shell), [role="main"]')) {
                    observer.disconnect();
                    shell.remove();
                  }
                }
                observer.observe(document.body, {
                  childList: true, subtree: true,
                  attributes: true, attributeFilter: ['role']
                });
                removeWhenReady();
              })();
            </script>
            """;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(this::completeIndexPage);
    }

    private void completeIndexPage(IndexHtmlResponse response) {
        Document document = response.getDocument();
        document.select("html").attr("lang", "id");
        if (document.title().isBlank()) {
            document.title("Cashflow");
        }
        document.body().prepend(SHELL);
    }
}