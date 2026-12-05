using System.Collections.Concurrent;

var builder = WebApplication.CreateBuilder(args);
var app = builder.Build();
const string Service = "audit-service";
var records = new ConcurrentDictionary<string, FraudAuditRecord>();
app.MapGet("/health", () => Results.Ok(new { service = Service, status = "UP" }));
app.MapGet("/api/v1/audit/{id}", (string id) => Results.Ok(new { service = Service, id, status = "FOUND" }));
app.MapPost("/api/v1/audit/fraud-decision", (FraudAuditRequest request) => {
    if (string.IsNullOrWhiteSpace(request.OrderId) || request.RiskScore < 0 || request.RiskScore > 100 || string.IsNullOrWhiteSpace(request.Decision))
        return Results.BadRequest(new { error = "INVALID_FRAUD_AUDIT_REQUEST" });
    var record = new FraudAuditRecord(Guid.NewGuid().ToString(), request.OrderId, request.CustomerId, request.RiskScore, request.RiskLevel, request.Decision, request.Reason, DateTimeOffset.UtcNow);
    records[record.AuditId] = record;
    return Results.Accepted($"/api/v1/audit/{record.AuditId}", new { service = Service, accepted = true, record });
});
app.MapGet("/api/v1/audit/fraud-decision/{orderId}", (string orderId) =>
    Results.Ok(new { service = Service, records = records.Values.Where(x => x.OrderId == orderId) }));
app.Run();

record FraudAuditRequest(string OrderId, string? CustomerId, int RiskScore, string RiskLevel, string Decision, string? Reason);
record FraudAuditRecord(string AuditId, string OrderId, string? CustomerId, int RiskScore, string RiskLevel, string Decision, string? Reason, DateTimeOffset RecordedAt);
