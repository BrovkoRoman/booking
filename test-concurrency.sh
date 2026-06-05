echo "========================================"
echo "Тестирование конкурентного доступа"
echo "========================================"
echo ""

echo "[1/3] Получение токена..."
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"123","password":"password"}' | grep -o '"token":"[^"]*"' | cut -d'"' -f4)

if [ -z "$TOKEN" ]; then
    echo "Не удалось получить токен!"
    exit 1
fi
echo "Токен получен"
echo ""

echo "[2/3] Отправка 5 параллельных запросов..."

for i in {1..5}; do
    (
        RESPONSE=$(curl -s -w "\n%{http_code}" -X POST http://localhost:8080/api/bookings \
          -H "Authorization: Bearer $TOKEN" \
          -H "Content-Type: application/json" \
          -d '{"roomId":1,"startTime":"2025-01-16T02:00:00","endTime":"2025-01-16T03:00:00"}')
        
        HTTP_CODE=$(echo "$RESPONSE" | tail -n1)
        
        if [ "$HTTP_CODE" = "201" ]; then
            echo "Запрос $i: УСПЕХ (201)"
        elif [ "$HTTP_CODE" = "409" ]; then
            echo "Запрос $i: КОНФЛИКТ (409)"
        else
            echo "Запрос $i: ОШИБКА ($HTTP_CODE)"
        fi
    ) &
done

wait
echo ""

echo "[3/3] Проверка БД..."
BOOKING_COUNT=$(curl -s -X GET http://localhost:8080/api/bookings \
  -H "Authorization: Bearer $TOKEN" | grep -o '"id":' | wc -l)

echo "Всего броней: $BOOKING_COUNT"
echo ""