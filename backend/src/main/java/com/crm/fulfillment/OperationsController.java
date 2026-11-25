package com.crm.fulfillment;
import com.crm.common.ApiResponse;
import com.crm.inventory.InventoryService;
import com.crm.returns.ReturnService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class OperationsController {
 private final OperationsService service; private final InventoryService inventory; private final ReturnService returns;
 @GetMapping("/fulfillment/page") public ApiResponse<?> shippingPage(@RequestParam(defaultValue="orders") String kind,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="15") int pageSize,@RequestParam(defaultValue="") String keyword,@RequestParam(defaultValue="") String status){if(!java.util.List.of("orders","returns","stock").contains(kind))throw new com.crm.common.BusinessException("列表类型无效");return ApiResponse.ok(service.page(kind,page,pageSize,keyword,status));}
 @GetMapping("/after-sales/page") public ApiResponse<?> ticketPage(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="15") int pageSize,@RequestParam(defaultValue="") String keyword,@RequestParam(defaultValue="") String status){return ApiResponse.ok(service.page("tickets",page,pageSize,keyword,status));}
 @GetMapping("/fulfillment") public ApiResponse<?> shipping(){return ApiResponse.ok(service.shipping());}
 @GetMapping("/fulfillment/stock") public ApiResponse<?> stock(){return ApiResponse.ok(service.inventorySummary());}
 @GetMapping("/fulfillment/orders/{id}") public ApiResponse<?> order(@PathVariable Long id){return ApiResponse.ok(service.shippingDetail(id));}
 @PostMapping("/fulfillment/orders/{id}/shipments") public ApiResponse<?> ship(@PathVariable Long id,@RequestBody InventoryService.Shipment r){inventory.ship(id,r);return ApiResponse.ok(null);}
 @PostMapping("/fulfillment/orders/{id}/shipments/{shipment}/receive") public ApiResponse<?> receive(@PathVariable Long id,@PathVariable Long shipment){inventory.receive(id,shipment);return ApiResponse.ok(null);}
 @PostMapping("/fulfillment/orders/{id}/returns/{rid}/inspect") public ApiResponse<?> inspect(@PathVariable Long id,@PathVariable Long rid,@RequestBody ReturnService.Inspection r){returns.inspect(id,rid,r);return ApiResponse.ok(null);}
 @GetMapping("/after-sales") public ApiResponse<?> list(){return ApiResponse.ok(service.list());}
 @GetMapping("/after-sales/orders") public ApiResponse<?> orders(){return ApiResponse.ok(service.orderOptions());}
 @GetMapping("/after-sales/{id}") public ApiResponse<?> detail(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @PostMapping("/after-sales") public ApiResponse<?> create(@RequestBody OperationsService.NewTicket r){return ApiResponse.ok(service.create(r));}
 @PostMapping("/after-sales/{id}/progress") public ApiResponse<?> progress(@PathVariable Long id,@RequestBody OperationsService.Progress r){service.progress(id,r);return ApiResponse.ok(null);}
 @PostMapping("/after-sales/{id}/assign") public ApiResponse<?> assign(@PathVariable Long id,@RequestBody OperationsService.Assignment r){service.assign(id,r);return ApiResponse.ok(null);}
 @PostMapping("/after-sales/{id}/return-preview") public ApiResponse<?> preview(@PathVariable Long id,@RequestBody ReturnService.Application r){return ApiResponse.ok(service.previewReturn(id,r));}
 @PostMapping("/after-sales/{id}/returns") public ApiResponse<?> apply(@PathVariable Long id,@RequestBody ReturnService.Application r){service.applyReturn(id,r);return ApiResponse.ok(null);}
 @GetMapping("/fulfillment/orders/{id}/returns/{rid}/difference") public ApiResponse<?> difference(@PathVariable Long id,@PathVariable Long rid){return ApiResponse.ok(returns.differenceInfo(id,rid));}
 @PostMapping("/fulfillment/orders/{id}/returns/{rid}/difference") public ApiResponse<?> requestDifference(@PathVariable Long id,@PathVariable Long rid,@RequestBody ReturnService.DifferenceRequest r){returns.requestDifference(id,rid,r);return ApiResponse.ok(null);}
 @PostMapping("/fulfillment/orders/{id}/returns/{rid}/difference-withdraw") public ApiResponse<?> withdrawDifference(@PathVariable Long id,@PathVariable Long rid,@RequestBody ReturnService.DifferenceRequest r){returns.withdrawDifference(id,rid,r.reason());return ApiResponse.ok(null);}
 @GetMapping("/after-sales/{id}/difference") public ApiResponse<?> ticketDifference(@PathVariable Long id){return ApiResponse.ok(service.differenceInfo(id));}
 @PostMapping("/after-sales/{id}/difference") public ApiResponse<?> ticketDifferenceRequest(@PathVariable Long id,@RequestBody ReturnService.DifferenceRequest r){service.requestDifference(id,r);return ApiResponse.ok(null);}
 @PostMapping("/after-sales/{id}/difference-withdraw") public ApiResponse<?> ticketDifferenceWithdraw(@PathVariable Long id,@RequestBody ReturnService.DifferenceRequest r){service.withdrawDifference(id,r.reason());return ApiResponse.ok(null);}
}
