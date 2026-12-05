package main

import (
	"github.com/gin-gonic/gin"
	"net/http"
	"os"
	"sync"
	"time"
)

type CommerceEvent struct {
	EventType     string `json:"eventType" binding:"required"`
	ReservationID string `json:"reservationId" binding:"required"`
	OrderID       string `json:"orderId" binding:"required"`
	ProductID     string `json:"productId"`
	OccurredAt    string `json:"occurredAt"`
}

func main() {
	r := gin.Default()
	var mu sync.Mutex
	events := make([]CommerceEvent, 0)
	r.GET("/health", func(c *gin.Context) { c.JSON(http.StatusOK, gin.H{"service": "analytics-service", "status": "UP"}) })
	r.GET("/api/v1/analytics/:id", func(c *gin.Context) {
		c.JSON(http.StatusOK, gin.H{"service": "analytics-service", "id": c.Param("id"), "status": "FOUND"})
	})
	r.POST("/api/v1/analytics", func(c *gin.Context) {
		var event CommerceEvent
		if err := c.ShouldBindJSON(&event); err != nil {
			c.JSON(http.StatusBadRequest, gin.H{"error": "INVALID_EVENT", "message": err.Error()})
			return
		}
		if event.EventType != "InventoryReservationExpired" {
			c.JSON(http.StatusBadRequest, gin.H{"error": "UNSUPPORTED_EVENT_TYPE"})
			return
		}
		if event.OccurredAt == "" {
			event.OccurredAt = time.Now().UTC().Format(time.RFC3339)
		}
		mu.Lock()
		events = append(events, event)
		count := len(events)
		mu.Unlock()
		c.JSON(http.StatusAccepted, gin.H{"service": "analytics-service", "accepted": true, "eventCount": count, "event": event})
	})
	r.GET("/api/v1/analytics/reservation-expiry", func(c *gin.Context) {
		mu.Lock()
		defer mu.Unlock()
		c.JSON(http.StatusOK, gin.H{"service": "analytics-service", "expiredReservationEvents": events, "count": len(events)})
	})
	port := os.Getenv("PORT")
	if port == "" {
		port = "8020"
	}
	_ = r.Run(":" + port)
}
