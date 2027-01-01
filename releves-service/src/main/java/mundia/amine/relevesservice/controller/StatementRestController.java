package mundia.amine.relevesservice.controller;

import mundia.amine.relevesservice.dto.MonthlyStatementDetailView;
import mundia.amine.relevesservice.dto.MonthlyStatementView;
import mundia.amine.relevesservice.dto.StatementGenerationResult;
import mundia.amine.relevesservice.entities.MonthlyStatement;
import mundia.amine.relevesservice.security.CurrentUserProvider;
import mundia.amine.relevesservice.service.StatementJobService;
import mundia.amine.relevesservice.service.StatementPdfService;
import mundia.amine.relevesservice.service.StatementQueryService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/statements")
public class StatementRestController {

    private final CurrentUserProvider currentUserProvider;
    private final StatementJobService jobService;
    private final StatementQueryService queryService;
    private final StatementPdfService pdfService;

    public StatementRestController(CurrentUserProvider currentUserProvider,
                                   StatementJobService jobService,
                                   StatementQueryService queryService,
                                   StatementPdfService pdfService) {
        this.currentUserProvider = currentUserProvider;
        this.jobService = jobService;
        this.queryService = queryService;
        this.pdfService = pdfService;
    }

    @PostMapping("/generate")
    public StatementGenerationResult generate(@RequestParam String month) {
        currentUserProvider.get().requireAdvisor();
        return jobService.generate(month);
    }

    @GetMapping
    public List<MonthlyStatementView> list(@RequestParam(required = false) String month) {
        return queryService.list(currentUserProvider.get(), month).stream()
                .map(MonthlyStatementView::from)
                .toList();
    }

    @GetMapping("/{id}")
    public MonthlyStatementDetailView getById(@PathVariable Long id) {
        return MonthlyStatementDetailView.from(queryService.getAccessible(currentUserProvider.get(), id));
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        MonthlyStatement statement = queryService.getAccessible(currentUserProvider.get(), id);
        byte[] pdf = pdfService.renderPdf(statement);
        String shortAccount = statement.getAccountId().length() > 8
                ? statement.getAccountId().substring(0, 8)
                : statement.getAccountId();
        String filename = "releve-" + statement.getStatementMonth() + "-" + shortAccount + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(pdf);
    }
}
