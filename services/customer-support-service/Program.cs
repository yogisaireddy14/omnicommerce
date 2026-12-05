using System.Collections.Concurrent;

var builder = WebApplication.CreateBuilder(args);
var app = builder.Build();
const string Service = "customer-support-service";
var cases = new ConcurrentDictionary<string, FraudReviewCase>();
app.MapGet("/health", () => Results.Ok(new { service = Service, status = "UP" }));
app.MapGet("/api/v1/customer-support/{id}", (string id) => Results.Ok(new { service = Service, id, status = "FOUND" }));
app.MapPost("/api/v1/customer-support/fraud-review", (FraudReviewRequest request) => {
    if (string.IsNullOrWhiteSpace(request.OrderId) || request.RiskScore < 0 || request.RiskScore > 100 || string.IsNullOrWhiteSpace(request.Decision))
        return Results.BadRequest(new { error = "INVALID_FRAUD_REVIEW_REQUEST" });
    var review = new FraudReviewCase(Guid.NewGuid().ToString(), request.OrderId, request.CustomerId, request.RiskScore, request.RiskLevel, request.Decision, request.Reason, "OPEN", DateTimeOffset.UtcNow);
    cases[review.CaseId] = review;
    return Results.Created($"/api/v1/customer-support/fraud-review/{review.CaseId}", new { service = Service, review });
});
app.MapGet("/api/v1/customer-support/fraud-review/{caseId}", (string caseId) =>
    cases.TryGetValue(caseId, out var review) ? Results.Ok(review) : Results.NotFound());
app.Run();

record FraudReviewRequest(string OrderId, string? CustomerId, int RiskScore, string RiskLevel, string Decision, string? Reason);
record FraudReviewCase(string CaseId, string OrderId, string? CustomerId, int RiskScore, string RiskLevel, string Decision, string? Reason, string Status, DateTimeOffset CreatedAt);
