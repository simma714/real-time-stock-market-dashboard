// InfosysSpringBoardStockDashboard.java
// FIXED VERSION - No External Dependencies

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.text.DecimalFormat;
import java.util.concurrent.Executors;

public class InfosysSpringBoardStockDashboard {

    // Stock Price Data Class
    static class StockPrice {
        private String symbol;
        private double open;
        private double high;
        private double low;
        private double close;
        private long volume;
        private LocalDateTime datetime;
        private Double sma20;
        private Double ema20;
        private Double rsi14;

        public StockPrice(String symbol, LocalDateTime datetime, double open, double high,
                          double low, double close, long volume) {
            this.symbol = symbol;
            this.datetime = datetime;
            this.open = open;
            this.high = high;
            this.low = low;
            this.close = close;
            this.volume = volume;
        }

        // Getters
        public String getSymbol() { return symbol; }
        public LocalDateTime getDatetime() { return datetime; }
        public double getOpen() { return open; }
        public double getHigh() { return high; }
        public double getLow() { return low; }
        public double getClose() { return close; }
        public long getVolume() { return volume; }
        public Double getSma20() { return sma20; }
        public void setSma20(Double sma20) { this.sma20 = sma20; }
        public Double getEma20() { return ema20; }
        public void setEma20(Double ema20) { this.ema20 = ema20; }
        public Double getRsi14() { return rsi14; }
        public void setRsi14(Double rsi14) { this.rsi14 = rsi14; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("symbol", symbol);
            map.put("datetime", datetime.toString());
            map.put("open", open);
            map.put("high", high);
            map.put("low", low);
            map.put("close", close);
            map.put("volume", volume);
            map.put("sma20", sma20);
            map.put("ema20", ema20);
            map.put("rsi14", rsi14);
            return map;
        }
    }

    // Stock Data Class
    static class StockData {
        private String ticker;
        private List<StockPrice> prices;
        private double lastClose;
        private double change;
        private double percentChange;
        private double high;
        private double low;
        private long volume;

        public StockData(String ticker, List<StockPrice> prices) {
            this.ticker = ticker;
            this.prices = prices;
            calculateMetrics();
        }

        private void calculateMetrics() {
            if (prices == null || prices.isEmpty()) return;

            this.lastClose = prices.get(prices.size() - 1).getClose();
            double firstClose = prices.get(0).getClose();
            this.change = lastClose - firstClose;
            this.percentChange = (change / firstClose) * 100;

            this.high = prices.stream().mapToDouble(StockPrice::getHigh).max().orElse(0);
            this.low = prices.stream().mapToDouble(StockPrice::getLow).min().orElse(0);
            this.volume = prices.stream().mapToLong(StockPrice::getVolume).sum();
        }

        // Getters
        public String getTicker() { return ticker; }
        public List<StockPrice> getPrices() { return prices; }
        public double getLastClose() { return lastClose; }
        public double getChange() { return change; }
        public double getPercentChange() { return percentChange; }
        public double getHigh() { return high; }
        public double getLow() { return low; }
        public long getVolume() { return volume; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("ticker", ticker);
            map.put("lastClose", lastClose);
            map.put("change", change);
            map.put("changePercent", percentChange);
            map.put("high", high);
            map.put("low", low);
            map.put("volume", volume);

            List<Map<String, Object>> pricesList = new ArrayList<>();
            for (StockPrice price : prices) {
                pricesList.add(price.toMap());
            }
            map.put("prices", pricesList);

            return map;
        }
    }

    // Simple JSON builder
    static class SimpleJsonBuilder {
        public static String toJson(Map<String, Object> map) {
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            boolean first = true;
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                if (!first) sb.append(",");
                sb.append("\"").append(entry.getKey()).append("\":");
                Object value = entry.getValue();
                if (value instanceof String) {
                    sb.append("\"").append(escapeJson((String) value)).append("\"");
                } else if (value instanceof Number || value instanceof Boolean) {
                    sb.append(value);
                } else if (value instanceof List) {
                    sb.append(toJsonArray((List<?>) value));
                } else if (value instanceof Map) {
                    sb.append(toJson((Map<String, Object>) value));
                } else if (value == null) {
                    sb.append("null");
                } else {
                    sb.append("\"").append(value).append("\"");
                }
                first = false;
            }
            sb.append("}");
            return sb.toString();
        }

        public static String toJsonArray(List<?> list) {
            StringBuilder sb = new StringBuilder();
            sb.append("[");
            boolean first = true;
            for (Object item : list) {
                if (!first) sb.append(",");
                if (item instanceof String) {
                    sb.append("\"").append(escapeJson((String) item)).append("\"");
                } else if (item instanceof Number || item instanceof Boolean) {
                    sb.append(item);
                } else if (item instanceof Map) {
                    sb.append(toJson((Map<String, Object>) item));
                } else if (item instanceof List) {
                    sb.append(toJsonArray((List<?>) item));
                } else if (item == null) {
                    sb.append("null");
                } else {
                    sb.append("\"").append(item).append("\"");
                }
                first = false;
            }
            sb.append("]");
            return sb.toString();
        }

        private static String escapeJson(String str) {
            return str.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\b", "\\b")
                    .replace("\f", "\\f")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
        }
    }

    // Stock Service
    static class StockService {
        public StockData fetchStockData(String ticker, String period, String interval) {
            try {
                // For demo purposes, we'll use sample data instead of Yahoo Finance API
                // This avoids network issues and makes it more reliable
                return generateSampleData(ticker);
            } catch (Exception e) {
                System.out.println("❌ Error fetching data for " + ticker + ": " + e.getMessage());
                return generateSampleData(ticker);
            }
        }

        private StockData generateSampleData(String ticker) {
            List<StockPrice> prices = new ArrayList<>();
            LocalDateTime now = LocalDateTime.now();
            Random rand = new Random();

            // Base price based on ticker for realism
            double basePrice = getBasePriceForTicker(ticker);

            // Generate realistic stock data
            double currentPrice = basePrice;
            for (int i = 30; i >= 0; i--) {
                LocalDateTime dateTime = now.minusDays(i);

                // Realistic price movement
                double fluctuation = (rand.nextDouble() - 0.5) * (basePrice * 0.02); // ±2% fluctuation
                currentPrice = Math.max(1, currentPrice + fluctuation);

                double open = currentPrice;
                double high = open + rand.nextDouble() * (basePrice * 0.01);
                double low = Math.max(1, open - rand.nextDouble() * (basePrice * 0.01));
                double close = open + (rand.nextDouble() - 0.5) * (basePrice * 0.015);
                long volume = 1000000 + rand.nextInt(5000000);

                prices.add(new StockPrice(ticker, dateTime, open, high, low, close, volume));
                currentPrice = close; // Next day starts from previous close
            }

            addTechnicalIndicators(prices);
            return new StockData(ticker, prices);
        }

        private double getBasePriceForTicker(String ticker) {
            switch (ticker.toUpperCase()) {
                case "INFY": return 1750.0;  // Infosys in INR
                case "TCS": return 3500.0;   // TCS in INR
                case "AAPL": return 180.0;   // Apple in USD
                case "GOOGL": return 140.0;  // Google in USD
                case "MSFT": return 380.0;   // Microsoft in USD
                case "AMZN": return 150.0;   // Amazon in USD
                default: return 100.0 + new Random().nextDouble() * 900;
            }
        }

        private void addTechnicalIndicators(List<StockPrice> prices) {
            if (prices.size() < 20) return;

            // Calculate SMA 20
            for (int i = 19; i < prices.size(); i++) {
                double sum = 0;
                for (int j = i - 19; j <= i; j++) {
                    sum += prices.get(j).getClose();
                }
                prices.get(i).setSma20(sum / 20);
            }

            // Calculate EMA 20
            double multiplier = 2.0 / (20 + 1);
            double ema = prices.get(0).getClose();
            for (int i = 1; i < prices.size(); i++) {
                ema = (prices.get(i).getClose() - ema) * multiplier + ema;
                if (i >= 19) {
                    prices.get(i).setEma20(ema);
                }
            }

            // Calculate RSI 14
            for (int i = 14; i < prices.size(); i++) {
                double avgGain = 0;
                double avgLoss = 0;

                for (int j = i - 13; j <= i; j++) {
                    double change = prices.get(j).getClose() - prices.get(j - 1).getClose();
                    if (change > 0) {
                        avgGain += change;
                    } else {
                        avgLoss -= change;
                    }
                }

                avgGain /= 14;
                avgLoss /= 14;

                double rs = avgLoss == 0 ? 100 : avgGain / avgLoss;
                double rsi = 100 - (100 / (1 + rs));
                prices.get(i).setRsi14(rsi);
            }
        }
    }

    // Web Dashboard Server - FIXED VERSION
    static class WebDashboard {
        private static StockService stockService = new StockService();
        private static final int PORT = 8080;
        private static HttpServer server;

        public static void start() {
            try {
                System.out.println("🚀 Starting Web Server on port " + PORT + "...");
                server = HttpServer.create(new InetSocketAddress("localhost", PORT), 0);

                // Set up routes
                server.createContext("/", new DashboardHandler());
                server.createContext("/api/stock", new StockApiHandler());
                server.createContext("/api/realtime", new RealTimeApiHandler());

                server.setExecutor(Executors.newCachedThreadPool());
                server.start();

                System.out.println("✅ Web Server Started Successfully!");
                System.out.println("📊 Open your browser and go to: http://localhost:" + PORT);
                System.out.println("⏹️  Press Ctrl+C to stop the server");

                // Add shutdown hook
                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    System.out.println("\n🛑 Shutting down server...");
                    if (server != null) {
                        server.stop(0);
                    }
                }));

            } catch (IOException e) {
                System.out.println("❌ Failed to start server: " + e.getMessage());
                System.out.println("💡 Try these solutions:");
                System.out.println("   1. Check if port 8080 is already in use");
                System.out.println("   2. Run as administrator if needed");
                System.out.println("   3. Try a different port");
            } catch (Exception e) {
                System.out.println("❌ Unexpected error: " + e.getMessage());
            }
        }

        public static void stop() {
            if (server != null) {
                server.stop(0);
                System.out.println("🛑 Server stopped");
            }
        }

        static class DashboardHandler implements HttpHandler {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                try {
                    System.out.println("📨 Handling request: " + exchange.getRequestURI());
                    String response = getDashboardHTML();
                    sendResponse(exchange, 200, response, "text/html; charset=UTF-8");
                } catch (Exception e) {
                    System.out.println("❌ Error in DashboardHandler: " + e.getMessage());
                    sendResponse(exchange, 500, "Internal Server Error", "text/plain");
                }
            }

            private String getDashboardHTML() {
                return """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                        <meta charset="UTF-8">
                        <meta name="viewport" content="width=device-width, initial-scale=1.0">
                        <title>Infosys SpringBoard - Stock Dashboard</title>
                        <script src="https://cdn.plot.ly/plotly-latest.min.js"></script>
                        <style>
                            * { margin: 0; padding: 0; box-sizing: border-box; }
                            body { 
                                font-family: 'Arial', sans-serif; 
                                background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
                                min-height: 100vh; padding: 20px; 
                            }
                            .container { max-width: 1200px; margin: 0 auto; }
                            .header { 
                                text-align: center; color: white; margin-bottom: 20px; 
                                padding: 20px; 
                            }
                            .header h1 { 
                                font-size: 2rem; margin-bottom: 10px; 
                                color: white;
                            }
                            .dashboard { 
                                display: grid; 
                                grid-template-columns: 280px 1fr; 
                                gap: 20px; 
                                height: 80vh;
                            }
                            .sidebar, .main-content { 
                                background: white; padding: 20px; 
                                border-radius: 10px; box-shadow: 0 4px 6px rgba(0,0,0,0.1);
                            }
                            .form-group { margin-bottom: 15px; }
                            .form-group label { display: block; margin-bottom: 5px; font-weight: bold; }
                            .form-control { 
                                width: 100%; padding: 8px; border: 1px solid #ddd; 
                                border-radius: 5px; font-size: 14px; 
                            }
                            .btn { 
                                background: #4CAF50; color: white; border: none; padding: 10px; 
                                border-radius: 5px; cursor: pointer; width: 100%; font-size: 14px;
                            }
                            .btn:hover { background: #45a049; }
                            .metrics-grid { 
                                display: grid; grid-template-columns: repeat(2, 1fr); 
                                gap: 10px; margin-bottom: 15px; 
                            }
                            .metric-card { 
                                background: #f8f9fa; padding: 15px; border-radius: 5px; 
                                border-left: 4px solid #4CAF50;
                            }
                            .metric-value { font-size: 1.2rem; font-weight: bold; margin: 5px 0; }
                            .chart-container { 
                                background: white; padding: 15px; border-radius: 5px; 
                                margin-bottom: 15px; border: 1px solid #ddd;
                            }
                            .positive { color: #4CAF50; }
                            .negative { color: #f44336; }
                            .data-table { 
                                width: 100%; border-collapse: collapse; margin-top: 10px;
                                font-size: 12px;
                            }
                            .data-table th, .data-table td { 
                                padding: 8px; text-align: left; border-bottom: 1px solid #ddd; 
                            }
                            .data-table th { background: #f8f9fa; font-weight: bold; }
                            .loading { text-align: center; padding: 20px; color: #666; }
                        </style>
                    </head>
                    <body>
                        <div class="container">
                            <div class="header">
                                <h1>📈 Infosys SpringBoard Stock Dashboard</h1>
                                <p>Real-time Market Analysis & Technical Indicators</p>
                            </div>
                            
                            <div class="dashboard">
                                <div class="sidebar">
                                    <h3 style="margin-bottom: 15px;">Chart Parameters</h3>
                                    <div class="form-group">
                                        <label>Stock Ticker</label>
                                        <input type="text" id="ticker" class="form-control" value="INFY" placeholder="e.g., INFY, AAPL">
                                    </div>
                                    <div class="form-group">
                                        <label>Time Period</label>
                                        <select id="period" class="form-control">
                                            <option value="1d">1 Day</option>
                                            <option value="5d">5 Days</option>
                                            <option value="1mo" selected>1 Month</option>
                                            <option value="3mo">3 Months</option>
                                        </select>
                                    </div>
                                    <div class="form-group">
                                        <label>Chart Type</label>
                                        <select id="chartType" class="form-control">
                                            <option value="line">Line Chart</option>
                                            <option value="candlestick">Candlestick Chart</option>
                                        </select>
                                    </div>
                                    <button class="btn" onclick="loadStockData()" style="margin-bottom: 15px;">
                                        📊 Update Chart
                                    </button>
                                    
                                    <div style="border-top: 1px solid #eee; padding-top: 15px;">
                                        <h4>Quick Stocks</h4>
                                        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 5px;">
                                            <button class="btn" onclick="setTicker('INFY')" style="background: #2196F3; padding: 5px; font-size: 12px;">INFY</button>
                                            <button class="btn" onclick="setTicker('TCS')" style="background: #2196F3; padding: 5px; font-size: 12px;">TCS</button>
                                            <button class="btn" onclick="setTicker('AAPL')" style="background: #2196F3; padding: 5px; font-size: 12px;">AAPL</button>
                                            <button class="btn" onclick="setTicker('GOOGL')" style="background: #2196F3; padding: 5px; font-size: 12px;">GOOGL</button>
                                        </div>
                                    </div>
                                </div>
                                
                                <div class="main-content">
                                    <div id="metrics" class="metrics-grid">
                                        <div class="loading">Click "Update Chart" to load stock data</div>
                                    </div>
                                    
                                    <div class="chart-container">
                                        <div id="chart" style="height: 300px;"></div>
                                    </div>
                                    
                                    <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 15px;">
                                        <div class="chart-container">
                                            <h4>Technical Indicators</h4>
                                            <div id="indicatorsTable"></div>
                                        </div>
                                        <div class="chart-container">
                                            <h4>Recent Data</h4>
                                            <div id="historicalTable"></div>
                                        </div>
                                    </div>
                                </div>
                            </div>
                        </div>
                        
                        <script>
                            function setTicker(ticker) {
                                document.getElementById('ticker').value = ticker;
                                loadStockData();
                            }
                            
                            async function loadStockData() {
                                const ticker = document.getElementById('ticker').value;
                                const period = document.getElementById('period').value;
                                const chartType = document.getElementById('chartType').value;
                                
                                document.getElementById('metrics').innerHTML = '<div class="loading">Loading data for ' + ticker + '...</div>';
                                document.getElementById('chart').innerHTML = '<div class="loading">Loading chart...</div>';
                                
                                try {
                                    const response = await fetch('/api/stock?ticker=' + ticker + '&period=' + period);
                                    if (!response.ok) throw new Error('Server error');
                                    const data = await response.json();
                                    updateDashboard(data, chartType);
                                } catch (error) {
                                    document.getElementById('metrics').innerHTML = '<div class="loading" style="color: red;">Error loading data: ' + error.message + '</div>';
                                }
                            }
                            
                            function updateDashboard(data, chartType) {
                                // Update metrics
                                const metricsDiv = document.getElementById('metrics');
                                const changeClass = data.change >= 0 ? 'positive' : 'negative';
                                const changeSymbol = data.change >= 0 ? '↗' : '↘';
                                
                                metricsDiv.innerHTML = `
                                    <div class="metric-card">
                                        <div style="font-size: 0.9rem; color: #666;">Current Price</div>
                                        <div class="metric-value">$${data.lastClose.toFixed(2)}</div>
                                        <div class="${changeClass}" style="font-size: 0.8rem;">
                                            ${changeSymbol} ${data.change >= 0 ? '+' : ''}${data.change.toFixed(2)} (${data.changePercent.toFixed(2)}%)
                                        </div>
                                    </div>
                                    <div class="metric-card">
                                        <div style="font-size: 0.9rem; color: #666;">Today's High</div>
                                        <div class="metric-value">$${data.high.toFixed(2)}</div>
                                        <div style="font-size: 0.8rem; color: #666;">All Time</div>
                                    </div>
                                    <div class="metric-card">
                                        <div style="font-size: 0.9rem; color: #666;">Today's Low</div>
                                        <div class="metric-value">$${data.low.toFixed(2)}</div>
                                        <div style="font-size: 0.8rem; color: #666;">All Time</div>
                                    </div>
                                    <div class="metric-card">
                                        <div style="font-size: 0.9rem; color: #666;">Volume</div>
                                        <div class="metric-value">${formatNumber(data.volume)}</div>
                                        <div style="font-size: 0.8rem; color: #666;">Shares</div>
                                    </div>
                                `;
                                
                                // Update chart
                                updateChart(data, chartType);
                                updateTables(data);
                            }
                            
                            function updateChart(data, chartType) {
                                const dates = data.prices.map(p => p.datetime.substring(0, 10)); // Just date part
                                const closes = data.prices.map(p => p.close);
                                const opens = data.prices.map(p => p.open);
                                const highs = data.prices.map(p => p.high);
                                const lows = data.prices.map(p => p.low);
                                
                                const traces = [];
                                
                                if (chartType === 'candlestick') {
                                    traces.push({
                                        x: dates, open: opens, high: highs, low: lows, close: closes,
                                        type: 'candlestick', name: 'Price'
                                    });
                                } else {
                                    traces.push({
                                        x: dates, y: closes, type: 'scatter', mode: 'lines',
                                        name: 'Close Price', line: {color: '#2196F3', width: 2}
                                    });
                                }
                                
                                const layout = {
                                    title: data.ticker + ' Stock Price',
                                    xaxis: {title: 'Date'},
                                    yaxis: {title: 'Price (USD)'},
                                    height: 300,
                                    showlegend: false,
                                    margin: {t: 30, r: 10, b: 40, l: 50}
                                };
                                
                                Plotly.newPlot('chart', traces, layout);
                            }
                            
                            function updateTables(data) {
                                // Technical Indicators
                                const lastPrice = data.prices[data.prices.length - 1];
                                let indicatorsHtml = '<table class="data-table">';
                                
                                if (lastPrice.sma20 !== null) {
                                    const signal = lastPrice.close > lastPrice.sma20 ? '🟢 Bullish' : '🔴 Bearish';
                                    indicatorsHtml += `<tr><td>SMA 20</td><td>$${lastPrice.sma20.toFixed(2)}</td><td>${signal}</td></tr>`;
                                }
                                if (lastPrice.ema20 !== null) {
                                    const signal = lastPrice.close > lastPrice.ema20 ? '🟢 Bullish' : '🔴 Bearish';
                                    indicatorsHtml += `<tr><td>EMA 20</td><td>$${lastPrice.ema20.toFixed(2)}</td><td>${signal}</td></tr>`;
                                }
                                if (lastPrice.rsi14 !== null) {
                                    let rsiSignal = '🟡 Neutral';
                                    if (lastPrice.rsi14 > 70) rsiSignal = '🔴 Overbought';
                                    else if (lastPrice.rsi14 < 30) rsiSignal = '🟢 Oversold';
                                    indicatorsHtml += `<tr><td>RSI 14</td><td>${lastPrice.rsi14.toFixed(1)}</td><td>${rsiSignal}</td></tr>`;
                                }
                                indicatorsHtml += '</table>';
                                document.getElementById('indicatorsTable').innerHTML = indicatorsHtml;
                                
                                // Historical Data
                                let historicalHtml = '<table class="data-table"><tr><th>Date</th><th>Close</th><th>Vol</th></tr>';
                                const recentPrices = data.prices.slice(-6);
                                recentPrices.forEach(price => {
                                    const date = new Date(price.datetime).toLocaleDateString();
                                    historicalHtml += `<tr>
                                        <td>${date}</td>
                                        <td>$${price.close.toFixed(2)}</td>
                                        <td>${formatNumber(price.volume)}</td>
                                    </tr>`;
                                });
                                historicalHtml += '</table>';
                                document.getElementById('historicalTable').innerHTML = historicalHtml;
                            }
                            
                            function formatNumber(num) {
                                if (num >= 1000000) return (num / 1000000).toFixed(1) + 'M';
                                if (num >= 1000) return (num / 1000).toFixed(1) + 'K';
                                return num.toString();
                            }
                            
                            // Load initial data when page loads
                            setTimeout(() => loadStockData(), 1000);
                        </script>
                    </body>
                    </html>
                    """;
            }
        }

        static class StockApiHandler implements HttpHandler {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                try {
                    String query = exchange.getRequestURI().getQuery();
                    Map<String, String> params = parseQuery(query);

                    String ticker = params.getOrDefault("ticker", "INFY");
                    String period = params.getOrDefault("period", "1mo");

                    System.out.println("📊 Fetching data for: " + ticker);

                    String interval = getIntervalFromPeriod(period);
                    StockData stockData = stockService.fetchStockData(ticker, period, interval);

                    String response = SimpleJsonBuilder.toJson(stockData.toMap());
                    sendResponse(exchange, 200, response, "application/json");

                } catch (Exception e) {
                    System.out.println("❌ Error in StockApiHandler: " + e.getMessage());
                    sendResponse(exchange, 500, "{\"error\":\"Internal Server Error\"}", "application/json");
                }
            }

            private String getIntervalFromPeriod(String period) {
                switch (period) {
                    case "1d": return "1m";
                    case "5d": return "5m";
                    case "1mo": return "1h";
                    case "3mo": return "1d";
                    default: return "1d";
                }
            }
        }

        static class RealTimeApiHandler implements HttpHandler {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                try {
                    String[] symbols = {"INFY", "TCS", "AAPL", "GOOGL"};
                    List<Map<String, Object>> stocksList = new ArrayList<>();

                    for (String symbol : symbols) {
                        StockData data = stockService.fetchStockData(symbol, "1d", "1m");
                        if (data != null) {
                            Map<String, Object> stockMap = new HashMap<>();
                            stockMap.put("symbol", symbol);
                            stockMap.put("price", data.getLastClose());
                            stockMap.put("change", data.getChange());
                            stockMap.put("changePercent", data.getPercentChange());
                            stocksList.add(stockMap);
                        }
                    }

                    String response = SimpleJsonBuilder.toJsonArray(stocksList);
                    sendResponse(exchange, 200, response, "application/json");

                } catch (Exception e) {
                    System.out.println("❌ Error in RealTimeApiHandler: " + e.getMessage());
                    sendResponse(exchange, 500, "[]", "application/json");
                }
            }
        }

        private static void sendResponse(HttpExchange exchange, int statusCode, String response, String contentType) throws IOException {
            try {
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(statusCode, response.getBytes().length);

                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();
            } catch (Exception e) {
                System.out.println("❌ Error sending response: " + e.getMessage());
            }
        }

        private static Map<String, String> parseQuery(String query) {
            Map<String, String> params = new HashMap<>();
            if (query != null) {
                for (String param : query.split("&")) {
                    String[] pair = param.split("=");
                    if (pair.length == 2) {
                        params.put(pair[0], pair[1]);
                    }
                }
            }
            return params;
        }
    }

    // Console Dashboard
    static class ConsoleDashboard {
        private StockService stockService = new StockService();
        private Scanner scanner = new Scanner(System.in);

        public void start() {
            System.out.println("💻 Starting Console Dashboard...");

            while (true) {
                showMenu();
                int choice = getIntInput("Choose option (1-4): ", 1, 4);

                switch (choice) {
                    case 1:
                        analyzeStock();
                        break;
                    case 2:
                        showRealTimeStocks();
                        break;
                    case 3:
                        showSampleAnalysis();
                        break;
                    case 4:
                        return;
                }

                System.out.println("\nPress Enter to continue...");
                scanner.nextLine();
            }
        }

        private void showMenu() {
            System.out.println("\n" + "=".repeat(60));
            System.out.println("           INFOSYS SPRINGBOARD STOCK DASHBOARD");
            System.out.println("=".repeat(60));
            System.out.println("1. 📈 Analyze Stock");
            System.out.println("2. ⚡ Real-time Stocks");
            System.out.println("3. 📊 Sample Analysis");
            System.out.println("4. 🚪 Back to Main Menu");
        }

        private void analyzeStock() {
            System.out.print("\nEnter stock symbol: ");
            String ticker = scanner.next().toUpperCase();

            StockData data = stockService.fetchStockData(ticker, "1mo", "1d");
            if (data != null) {
                displayStockAnalysis(data);
            } else {
                System.out.println("❌ No data available for " + ticker);
            }
        }

        private void showRealTimeStocks() {
            System.out.println("\n⚡ REAL-TIME STOCKS");
            System.out.println("-".repeat(50));

            String[] symbols = {"INFY", "TCS", "AAPL", "GOOGL", "MSFT"};
            for (String symbol : symbols) {
                StockData data = stockService.fetchStockData(symbol, "1d", "1m");
                if (data != null) {
                    String trend = data.getChange() >= 0 ? "🟢" : "🔴";
                    System.out.printf("%s %-6s: $%6.2f (%s%.2f%%)%n",
                            trend, symbol, data.getLastClose(),
                            data.getChange() >= 0 ? "+" : "",
                            data.getPercentChange());
                }
            }
        }

        private void showSampleAnalysis() {
            System.out.println("\n📊 SAMPLE ANALYSIS - INFOSYS (INFY)");
            StockData data = stockService.fetchStockData("INFY", "1mo", "1d");
            if (data != null) {
                displayStockAnalysis(data);
            }
        }

        private void displayStockAnalysis(StockData data) {
            DecimalFormat df = new DecimalFormat("#,##0.00");
            String trend = data.getChange() >= 0 ? "📈" : "📉";

            System.out.println("\n" + "=".repeat(60));
            System.out.println("STOCK ANALYSIS: " + data.getTicker() + " " + trend);
            System.out.println("=".repeat(60));
            System.out.printf("Current Price: $%s%n", df.format(data.getLastClose()));
            System.out.printf("Change: %s%.2f (%.2f%%)%n",
                    data.getChange() >= 0 ? "+" : "",
                    data.getChange(), data.getPercentChange());
            System.out.printf("High: $%.2f | Low: $%.2f%n", data.getHigh(), data.getLow());
            System.out.printf("Volume: %,d%n", data.getVolume());

            // Show technical indicators
            StockPrice last = data.getPrices().get(data.getPrices().size() - 1);
            if (last.getRsi14() != null) {
                System.out.println("\n🔧 TECHNICAL INDICATORS:");
                System.out.printf("RSI 14: %.2f - %s%n", last.getRsi14(),
                        last.getRsi14() > 70 ? "🔴 Overbought" :
                                last.getRsi14() < 30 ? "🟢 Oversold" : "🟡 Neutral");
            }
        }

        private int getIntInput(String prompt, int min, int max) {
            while (true) {
                try {
                    System.out.print(prompt);
                    int value = scanner.nextInt();
                    scanner.nextLine(); // Consume newline
                    if (value >= min && value <= max) {
                        return value;
                    }
                    System.out.printf("Please enter a number between %d and %d%n", min, max);
                } catch (Exception e) {
                    System.out.println("Please enter a valid number");
                    scanner.nextLine(); // Clear invalid input
                }
            }
        }
    }

    // Main Method
    public static void main(String[] args) {
        System.out.println("🚀 Welcome to Infosys SpringBoard Stock Dashboard!");

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\n🎯 Choose Interface:");
            System.out.println("1. 🌐 Web Dashboard (Recommended)");
            System.out.println("2. 💻 Console Dashboard");
            System.out.println("3. 🚪 Exit");
            System.out.print("Enter your choice (1-3): ");

            try {
                int choice = scanner.nextInt();
                scanner.nextLine(); // Consume newline

                switch (choice) {
                    case 1:
                        startWebDashboard();
                        break;
                    case 2:
                        startConsoleDashboard();
                        break;
                    case 3:
                        System.out.println("👋 Thank you for using Infosys SpringBoard!");
                        return;
                    default:
                        System.out.println("❌ Invalid choice.");
                }
            } catch (Exception e) {
                System.out.println("❌ Invalid input.");
                scanner.nextLine();
            }
        }
    }

    private static void startWebDashboard() {
        WebDashboard.start();

        // Keep the main thread alive
        try {
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            System.out.println("Server interrupted");
        }
    }

    private static void startConsoleDashboard() {
        ConsoleDashboard console = new ConsoleDashboard();
        console.start();
    }
}