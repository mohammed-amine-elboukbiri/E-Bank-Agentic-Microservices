package mundia.amine.relevesservice.feign;

import mundia.amine.relevesservice.dto.AccountMonthlyOperationsDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "ebank-service")
public interface EbankRestClient {
    @GetMapping("/accounts/monthly-operations")
    List<AccountMonthlyOperationsDto> getMonthlyOperations(@RequestParam("month") String month);
}
