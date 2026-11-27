package org.delcom.ifs25035springbootcashflow.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25035springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25035springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25035springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25035springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25035springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25035springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25035springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25035springbootcashflow.domain.entity.User;
import org.delcom.ifs25035springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25035springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25035springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25035springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25035springbootcashflow.usecase.FinanceUseCase;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Cashflow")
public class FinanceView extends VerticalLayout {

    private final FinanceUseCase finance;
    private final FinanceAiUseCase financeAi;
    private final FinancePresenter presenter;
    private final FileStorage storage;
    private final User user;

    private final Grid<Transaction> grid = new Grid<>();
    private final TextField search = new TextField();
    private final ComboBox<TransactionTypeFilter> typeFilter = new ComboBox<>();
    private final ComboBox<SortOption> sort = new ComboBox<>();
    private final Span total = new Span();
    private final Span income = new Span();
    private final Span expense = new Span();
    private final Span balance = new Span();

    public FinanceView(FinanceUseCase finance, FinanceAiUseCase financeAi,
                       FinancePresenter presenter, FileStorage storage,
                       IUserRepository userRepository) {
        this.finance = finance;
        this.financeAi = financeAi;
        this.presenter = presenter;
        this.storage = storage;
        this.user = AuthSession.currentUser(userRepository);
        if (user == null) {
            return; // MainLayout akan mengalihkan ke /login
        }
        setSizeFull();
        add(buildSummary(), buildToolbar(), buildGrid());
        refresh();
    }

    private Component buildSummary() {
        HorizontalLayout row = new HorizontalLayout(
                card("Total Transaksi", total, null),
                card("Total Pemasukan", income, "income"),
                card("Total Pengeluaran", expense, "expense"),
                card("Saldo", balance, null));
        row.setWidthFull();
        row.getStyle().set("flex-wrap", "wrap");
        return row;
    }

    private Div card(String label, Span value, String cssClass) {
        Div box = new Div();
        box.addClassName("summary-card");
        Span title = new Span(label);
        title.addClassName("label");
        value.addClassName("value");
        if (cssClass != null) {
            value.addClassName(cssClass);
        }
        box.add(title, new Div(value));
        return box;
    }

    private Component buildToolbar() {
        search.setLabel("Cari");
        search.setPlaceholder("Cari keterangan...");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> refresh());

        typeFilter.setLabel("Tipe");
        typeFilter.setItems(TransactionTypeFilter.values());
        typeFilter.setItemLabelGenerator(TransactionTypeFilter::getLabel);
        typeFilter.setAllowCustomValue(false);
        typeFilter.setValue(TransactionTypeFilter.ALL);
        typeFilter.addValueChangeListener(e -> refresh());

        sort.setLabel("Urutkan");
        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::getLabel);
        sort.setAllowCustomValue(false);
        sort.setValue(SortOption.NEWEST_FIRST);
        sort.addValueChangeListener(e -> refresh());

        Button reload = new Button("Muat Ulang", VaadinIcon.REFRESH.create(), e -> refresh());
        Button generateAi = new Button("Generate AI", VaadinIcon.MAGIC.create(),
                e -> openAiDialog());
        generateAi.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button addIncome = new Button("Tambah Pemasukan", VaadinIcon.PLUS.create(),
                e -> openForm(TransactionType.INCOME));
        addIncome.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
        Button addExpense = new Button("Tambah Pengeluaran", VaadinIcon.MINUS.create(),
                e -> openForm(TransactionType.EXPENSE));
        addExpense.addThemeVariants(ButtonVariant.LUMO_ERROR);

        HorizontalLayout bar = new HorizontalLayout(search, typeFilter, sort, reload,
                generateAi, addIncome, addExpense);
        bar.setWidthFull();
        bar.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.END);
        bar.getStyle().set("flex-wrap", "wrap");
        return bar;
    }

    private Grid<Transaction> buildGrid() {
        grid.addColumn(Transaction::getId).setHeader("ID").setSortable(true)
                .setWidth("80px").setFlexGrow(0);
        grid.addColumn(Transaction::getDescription).setHeader("Keterangan").setSortable(true);
        grid.addColumn(t -> presenter.formatMoney(t.getAmount())).setHeader("Jumlah")
                .setComparator(Comparator.comparingLong(Transaction::getAmount));
        grid.addColumn(t -> presenter.typeLabel(t.getType())).setHeader("Tipe")
                .setComparator(Comparator.comparing(t -> t.getType().name()));
        grid.addComponentColumn(t -> proofThumbnail(t.getProofPath())).setHeader("Bukti");
        grid.addColumn(t -> presenter.formatDate(t.getCreatedAt())).setHeader("Waktu")
                .setComparator(Comparator.comparing(Transaction::getCreatedAt));
        grid.addComponentColumn(t -> {
            Button delete = new Button(VaadinIcon.TRASH.create(), e -> confirmDelete(t));
            delete.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
            delete.getElement().setAttribute("aria-label", "Hapus transaksi");
            return delete;
        }).setHeader("Aksi");
        GridStyles.apply(grid);
        return grid;
    }

    private Component proofThumbnail(String path) {
        if (path == null) {
            return new Span("-");
        }
        Image image = new Image(path, "Bukti transaksi");
        image.addClassName("proof-thumb");
        image.getElement().setAttribute("loading", "lazy");
        image.getElement().setAttribute("decoding", "async");
        image.addClickListener(e -> new ImagePreviewDialog(path).open());
        return image;
    }

    private void refresh() {
        List<Transaction> data = finance.search(user.getId(), search.getValue());
        TransactionTypeFilter filter = typeFilter.getValue() == null
                ? TransactionTypeFilter.ALL : typeFilter.getValue();
        data = data.stream().filter(filter::matches).toList();
        SortOption option = sort.getValue() == null ? SortOption.NEWEST_FIRST : sort.getValue();
        data = finance.sort(data, option);
        grid.setItems(data);

        FinanceUseCase.Summary summary = finance.getSummary(user.getId());
        total.setText(String.valueOf(summary.count()));
        income.setText(presenter.formatMoney(summary.income()));
        expense.setText(presenter.formatMoney(summary.expense()));
        balance.setText(presenter.formatMoney(summary.balance()));
    }

    private void openForm(TransactionType type) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(type == TransactionType.INCOME ? "Tambah Pemasukan" : "Tambah Pengeluaran");
        Span badge = new Span(presenter.typeLabel(type));
        badge.getElement().getThemeList().add("badge");
        dialog.getHeader().add(badge);
        dialog.setWidth("460px");

        TextField description = new TextField("Keterangan");
        description.setWidthFull();
        TextField amount = new TextField("Jumlah (Rp)");
        amount.setWidthFull();
        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setVisible(false);

        byte[][] fileData = new byte[1][];
        String[] fileName = new String[1];
        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            fileData[0] = data;
            fileName[0] = metadata.fileName();
        }));
        upload.setAcceptedFileTypes("image/*");
        upload.setMaxFiles(1);

        dialog.add(new VerticalLayout(description, amount,
                new Span("Bukti transaksi (opsional)"), upload, progress));

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Simpan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> {
            progress.setVisible(true);
            save.setEnabled(false);
            try {
                String proof = fileData[0] == null ? null : storage.save(fileName[0], fileData[0]);
                Transaction t = type == TransactionType.INCOME
                        ? finance.addIncome(user.getId(), description.getValue(), amount.getValue(), proof)
                        : finance.addExpense(user.getId(), description.getValue(), amount.getValue(), proof);
                Notification.show(presenter.successAdded(t));
                dialog.close();
                refresh();
            } catch (DomainException | IOException ex) {
                Notification.show(presenter.failure(ex.getMessage()))
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            } finally {
                progress.setVisible(false);
                save.setEnabled(true);
            }
        });
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    /** Dialog Generate AI: prompt -> proses (async) -> preview -> simpan. */
    private void openAiDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Generate AI");
        Span badge = new Span("AI");
        badge.getElement().getThemeList().add("badge");
        dialog.getHeader().add(badge);
        dialog.setWidth("560px");

        TextArea prompt = new TextArea("Catatan keuangan");
        prompt.setPlaceholder("Contoh: gajian 5 juta, makan siang 25 ribu, bayar listrik 300 ribu");
        prompt.setWidthFull();
        prompt.setMinHeight("120px");

        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setVisible(false);

        List<AiGeneratedTransaction> generated = new ArrayList<>();
        Grid<AiGeneratedTransaction> preview = new Grid<>();
        preview.addColumn(AiGeneratedTransaction::description).setHeader("Keterangan");
        preview.addColumn(t -> presenter.formatMoney(t.amount())).setHeader("Jumlah");
        preview.addColumn(t -> presenter.typeLabel(t.type())).setHeader("Tipe");
        preview.setAllRowsVisible(true);
        preview.setVisible(false);

        dialog.add(new VerticalLayout(prompt, progress, preview));

        Button cancel = new Button("Batal", e -> dialog.close());
        Button process = new Button("Proses AI");
        Button save = new Button("Tambahkan ke Catatan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.setEnabled(false);

        process.addClickListener(e -> {
            String text = prompt.getValue();
            UI ui = UI.getCurrent();
            progress.setVisible(true);
            process.setEnabled(false);
            save.setEnabled(false);
            preview.setVisible(false);
            ui.setPollInterval(500);

            Runnable finish = () -> {
                progress.setVisible(false);
                process.setEnabled(true);
                ui.setPollInterval(-1);
            };

            CompletableFuture.runAsync(() -> {
                try {
                    List<AiGeneratedTransaction> items = financeAi.generateTransactions(text);
                    ui.access(() -> {
                        generated.clear();
                        generated.addAll(items);
                        preview.setItems(generated);
                        preview.setVisible(true);
                        save.setEnabled(true);
                        finish.run();
                    });
                } catch (DomainException | RuntimeException ex) {
                    ui.access(() -> {
                        Notification.show(presenter.failure(ex.getMessage()))
                                .addThemeVariants(NotificationVariant.LUMO_ERROR);
                        finish.run();
                    });
                }
            });
        });

        save.addClickListener(e -> {
            try {
                List<Transaction> saved =
                        financeAi.saveGeneratedTransactions(user.getId(), new ArrayList<>(generated));
                Notification.show(saved.size() + " transaksi berhasil ditambahkan");
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                Notification.show(presenter.failure(ex.getMessage()))
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        dialog.getFooter().add(cancel, process, save);
        dialog.open();
    }

    private void confirmDelete(Transaction t) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Konfirmasi Hapus");
        Span badge = new Span("Hapus");
        badge.getElement().getThemeList().add("badge");
        dialog.getHeader().add(badge);
        dialog.add(new Span("Hapus transaksi " + presenter.formatRow(t) + " ?"));

        Button no = new Button("Batal", e -> dialog.close());
        Button yes = new Button("Hapus", e -> {
            try {
                finance.delete(user.getId(), t.getId());
                Notification.show(presenter.successDeleted(t.getId()));
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                Notification.show(presenter.failure(ex.getMessage()))
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        yes.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(no, yes);
        dialog.open();
    }
}