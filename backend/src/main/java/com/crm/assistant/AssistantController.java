package com.crm.assistant;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor @RequestMapping("/api/assistant")
public class AssistantController {
 private final AssistantAccountService accounts;
 @GetMapping("/sessions/{id}/account-capabilities") public ApiResponse<?> accountCapabilities(@PathVariable Long id){return ApiResponse.ok(accounts.capabilities(id));}
 @GetMapping("/sessions/{id}/accounts") public ApiResponse<?> accounts(@PathVariable Long id,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize,@RequestParam(defaultValue="all") String filter){return ApiResponse.ok(accounts.list(id,page,pageSize,filter));}
 @GetMapping("/sessions/{id}/orders/{oid}/account") public ApiResponse<?> account(@PathVariable Long id,@PathVariable Long oid,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize){return ApiResponse.ok(accounts.detail(id,oid,page,pageSize));}
 private final AssistantAfterSalesService afterSales;
 @GetMapping("/sessions/{id}/after-sales-capabilities") public ApiResponse<?> afterCapabilities(@PathVariable Long id){return ApiResponse.ok(afterSales.capabilities(id));}
 @GetMapping("/sessions/{id}/tickets") public ApiResponse<?> tickets(@PathVariable Long id,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize){return ApiResponse.ok(afterSales.tickets(id,page,pageSize));}
 @GetMapping("/sessions/{id}/tickets/{tid}") public ApiResponse<?> ticket(@PathVariable Long id,@PathVariable Long tid){return ApiResponse.ok(afterSales.ticket(id,tid));}
 @GetMapping("/sessions/{id}/orders/{oid}/returns") public ApiResponse<?> returnRecords(@PathVariable Long id,@PathVariable Long oid,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize){return ApiResponse.ok(afterSales.records(id,oid,page,pageSize));}
 @GetMapping("/sessions/{id}/operations") public ApiResponse<?> operations(@PathVariable Long id,@RequestParam String kind,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize,@RequestParam(defaultValue="") String keyword,@RequestParam(defaultValue="") String status){return ApiResponse.ok(orders.operationalPage(id,kind,page,pageSize,keyword,status));}
 @GetMapping("/sessions/{id}/operations/{oid}") public ApiResponse<?> operation(@PathVariable Long id,@PathVariable Long oid,@RequestParam(defaultValue="false") boolean ticket){return ApiResponse.ok(orders.operationalDetail(id,oid,ticket));}
 private final AssistantOrderService orders;
 @GetMapping("/sessions/{id}/order-capabilities") public ApiResponse<?> orderCapabilities(@PathVariable Long id){return ApiResponse.ok(orders.capabilities(id));}
 @GetMapping("/sessions/{id}/orders") public ApiResponse<?> orders(@PathVariable Long id,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize,@RequestParam(defaultValue="all") String filter){return ApiResponse.ok(orders.list(id,page,pageSize,filter));}
 @GetMapping("/sessions/{id}/orders/{oid}") public ApiResponse<?> order(@PathVariable Long id,@PathVariable Long oid){return ApiResponse.ok(orders.detail(id,oid));}
 private final AssistantService service;
 private final AssistantCustomerService customers;
 private final AssistantQuotationService quotations;
 @GetMapping("/sessions/{id}/quotations") public ApiResponse<?> quotations(@PathVariable Long id,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize){return ApiResponse.ok(quotations.list(id,page,pageSize));}
 @GetMapping("/sessions/{id}/quotations/{qid}") public ApiResponse<?> quotation(@PathVariable Long id,@PathVariable Long qid,@RequestParam(required=false) Integer revision){return ApiResponse.ok(quotations.detail(id,qid,revision));}
 @GetMapping("/sessions/{id}/quote-proposals") public ApiResponse<?> proposals(@PathVariable Long id,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize){return ApiResponse.ok(quotations.proposals(id,page,pageSize));}
 @PostMapping("/sessions/{id}/quote-proposals") public ApiResponse<?> prepare(@PathVariable Long id,@RequestBody AssistantQuotationService.Prepare r){return ApiResponse.ok(quotations.prepare(id,r));}
 @PostMapping("/sessions/{id}/quote-proposals/{pid}/refresh") public ApiResponse<?> refresh(@PathVariable Long id,@PathVariable Long pid,@RequestBody AssistantQuotationService.Confirmation c){return ApiResponse.ok(quotations.refresh(id,pid,c));}
 @PostMapping("/sessions/{id}/quote-proposals/{pid}/confirm") public ApiResponse<?> confirm(@PathVariable Long id,@PathVariable Long pid,@RequestBody AssistantQuotationService.Confirmation c){return ApiResponse.ok(quotations.confirm(id,pid,c));}
 public record LinkCustomer(@NotNull @Positive Long customerId) {}
 @GetMapping("/customers/page") public ApiResponse<?> customers(@RequestParam(defaultValue="") String keyword,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int pageSize){return ApiResponse.ok(customers.search(keyword,page,pageSize));}
 @PutMapping("/sessions/{id}/customer") public ApiResponse<?> link(@PathVariable Long id,@Valid @RequestBody LinkCustomer r){service.linkCustomer(id,r.customerId());return ApiResponse.ok(null);}
 @GetMapping("/sessions/{id}/customer-context") public ApiResponse<?> context(@PathVariable Long id){var data=new java.util.LinkedHashMap<>((java.util.Map<String,Object>)customers.context(service.linkedCustomer(id)));data.putAll(quotations.capabilities(id));return ApiResponse.ok(data);}
 @GetMapping("/sessions/{id}/customer-follows") public ApiResponse<?> follows(@PathVariable Long id,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize){return ApiResponse.ok(customers.follows(service.linkedCustomer(id),page,pageSize));}
 @GetMapping("/sessions/{id}/customer-prices") public ApiResponse<?> prices(@PathVariable Long id,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int pageSize){return ApiResponse.ok(customers.pricesPage(service.linkedCustomer(id),page,pageSize));}
 public record Title(@NotBlank @Size(max=100) String title) {}
 public record Message(@NotBlank @Size(max=6000) String text,
   @NotBlank @Pattern(regexp="[A-Za-z0-9-]{8,64}") String requestKey,
   @NotNull @Pattern(regexp="question|customer") String mode) {}
 @GetMapping("/sessions") public ApiResponse<?> list(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="false") boolean archived){return ApiResponse.ok(service.list(page,archived));}
 @PostMapping("/sessions") public ApiResponse<?> create(){return ApiResponse.ok(service.create());}
 @GetMapping("/sessions/{id}") public ApiResponse<?> detail(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @PutMapping("/sessions/{id}") public ApiResponse<?> rename(@PathVariable Long id,@Valid @RequestBody Title title){service.rename(id,title.title());return ApiResponse.ok(null);}
 @PutMapping("/sessions/{id}/summary") public ApiResponse<?> editSummary(@PathVariable Long id,@RequestBody AssistantService.SummaryEdit r){return ApiResponse.ok(service.editSummary(id,r));}
 @PostMapping("/sessions/{id}/summary/rebuild") public ApiResponse<?> rebuildSummary(@PathVariable Long id){return ApiResponse.ok(service.rebuildSummary(id));}
 @PostMapping("/sessions/{id}/restore") public ApiResponse<?> restore(@PathVariable Long id){service.restore(id);return ApiResponse.ok(null);}
 @PostMapping("/sessions/{id}/archive") public ApiResponse<?> archive(@PathVariable Long id){service.archive(id);return ApiResponse.ok(null);}
 @PostMapping("/sessions/{id}/messages") public ApiResponse<?> send(@PathVariable Long id,@Valid @RequestBody Message message,@RequestHeader("Authorization") String token){return ApiResponse.ok(service.send(id,message,token));}
 @PostMapping("/sessions/{id}/stop") public ApiResponse<?> stop(@PathVariable Long id){service.stop(id);return ApiResponse.ok(null);}
}
