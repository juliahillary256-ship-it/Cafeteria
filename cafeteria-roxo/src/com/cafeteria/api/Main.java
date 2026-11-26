package com.cafeteria.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {

    static class Pedido {
        int id;
        String cliente;
        String bebida;
        double preco;

        Pedido(int id, String cliente, String bebida, double preco) {
            this.id = id;
            this.cliente = cliente;
            this.bebida = bebida;
            this.preco = preco;
        }

        String toJson() {
            return String.format(
                Locale.US,
                "{\"id\": %d, \"cliente\": \"%s\", \"bebida\": \"%s\", \"preco\": %.2f}",
                id, escaparJson(cliente), escaparJson(bebida), preco
            );
        }

        private String escaparJson(String texto) {
            return texto == null ? "" : texto.replace("\"", "\\\"");
        }
    }

    private static final List<Pedido> pedidos = new ArrayList<>();
    private static int proximoId = 1;

    public static void main(String[] args) throws IOException {
        pedidos.add(new Pedido(proximoId++, "Camila", "Café Roxo Especial", 9.00));
        pedidos.add(new Pedido(proximoId++, "Rafael", "Latte Violeta", 13.50));
        pedidos.add(new Pedido(proximoId++, "Juliana", "Mocha Ametista", 16.00));

        int porta = 8083;
        HttpServer server = HttpServer.create(new InetSocketAddress(porta), 0);
        
        server.createContext("/", new SiteHandler());
        server.createContext("/pedidos", new PedidoHandler());
        
        server.setExecutor(null);
        server.start();

        System.out.println("============================================================");
        System.out.println("Servidor da Cafeteria roxo rodando com sucesso!");
        System.out.println("ABRA NO SEU NAVEGADOR: http://localhost:" + porta);
        System.out.println("============================================================");
    }

    static class SiteHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String html = """
<!DOCTYPE html>
<html lang="pt-BR">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Cafeteria Roxa • Painel Interativo</title>
  <link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700&display=swap" rel="stylesheet">
  <style>
    :root {
      --bg: #09060f;
      --card: #130f1c;
      --card-hover: #1b1528;
      --border: #2a203f;
      --accent: #8b5cf6;
      --accent-hover: #a78bfa;
      --text: #f3f0ff;
      --muted: #a79cb8;
      --success: #10b981;
    }
    * { box-sizing: border-box; margin: 0; padding: 0; font-family: 'Plus Jakarta Sans', sans-serif; }
    body {
      background: radial-gradient(circle at top right, #241438 0%, var(--bg) 50%);
      color: var(--text);
      min-height: 100vh;
      padding: 2rem 1rem;
    }
    .container { max-width: 1000px; margin: 0 auto; }
    header {
      display: flex; justify-content: space-between; align-items: center;
      margin-bottom: 2.5rem; padding-bottom: 1.5rem; border-bottom: 1px solid var(--border);
      flex-wrap: wrap; gap: 1rem;
    }
    .brand { display: flex; align-items: center; gap: 0.85rem; }
    .logo {
      width: 48px; height: 48px; border-radius: 14px;
      background: linear-gradient(135deg, #a78bfa, #7c3aed);
      display: grid; place-items: center; font-size: 1.5rem; box-shadow: 0 8px 25px rgba(139, 92, 246, 0.35);
    }
    h1 { font-size: 1.6rem; font-weight: 700; letter-spacing: -0.02em; color: #fff; }
    .subtitle { color: var(--muted); font-size: 0.875rem; }
    .badge {
      background: rgba(139, 92, 246, 0.12); color: #c4b5fd;
      border: 1px solid rgba(139, 92, 246, 0.35); padding: 0.4rem 0.9rem;
      border-radius: 999px; font-size: 0.8rem; font-weight: 600;
      display: flex; align-items: center; gap: 0.4rem;
    }
    .dot { width: 8px; height: 8px; border-radius: 50%; background: #a78bfa; animation: pulse 2s infinite; }
    @keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.4; } }

    .grid { display: grid; grid-template-columns: 360px 1fr; gap: 1.75rem; align-items: start; }
    @media (max-width: 820px) { .grid { grid-template-columns: 1fr; } }

    .panel {
      background: var(--card); border: 1px solid var(--border);
      border-radius: 18px; padding: 1.6rem; box-shadow: 0 12px 35px rgba(0,0,0,0.4);
    }
    .panel h2 { font-size: 1.1rem; margin-bottom: 0.35rem; display: flex; align-items: center; gap: 0.5rem; color: #fff; }
    .method-tag {
      font-size: 0.7rem; font-weight: 700; padding: 0.2rem 0.5rem; border-radius: 6px;
      text-transform: uppercase; letter-spacing: 0.05em;
    }
    .post-tag { background: rgba(167, 139, 250, 0.18); color: #ddd6fe; border: 1px solid rgba(167, 139, 250, 0.35); }
    .get-tag { background: rgba(124, 58, 237, 0.2); color: #c084fc; border: 1px solid rgba(124, 58, 237, 0.4); }

    .form-group { margin-top: 1.1rem; }
    label { display: block; font-size: 0.82rem; color: var(--muted); margin-bottom: 0.4rem; font-weight: 500; }
    input, select {
      width: 100%; padding: 0.75rem 0.9rem; border-radius: 10px;
      background: #09060f; border: 1px solid var(--border); color: var(--text);
      font-size: 0.95rem; outline: none; transition: border-color 0.2s;
    }
    input:focus, select:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(139, 92, 246, 0.2); }

    button {
      width: 100%; margin-top: 1.4rem; padding: 0.85rem; border: none; border-radius: 10px;
      background: linear-gradient(135deg, #8b5cf6, #6d28d9); color: white;
      font-weight: 600; font-size: 0.95rem; cursor: pointer; transition: transform 0.15s, filter 0.2s;
      box-shadow: 0 4px 15px rgba(139, 92, 246, 0.3);
    }
    button:hover { filter: brightness(1.1); transform: translateY(-1px); }
    button:active { transform: translateY(0); }

    .btn-refresh {
      width: auto; margin-top: 0; padding: 0.45rem 0.85rem; font-size: 0.8rem;
      background: #1f1730; border: 1px solid var(--border); color: #d8b4fe;
    }
    .btn-refresh:hover { background: #2d2146; }

    .list-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.2rem; }
    .orders-list { display: flex; flex-direction: column; gap: 0.85rem; max-height: 380px; overflow-y: auto; padding-right: 4px; }
    .order-card {
      background: #0b0813; border: 1px solid var(--border); border-radius: 12px;
      padding: 1rem 1.2rem; display: flex; justify-content: space-between; align-items: center;
      transition: all 0.2s; animation: fadeIn 0.3s ease;
    }
    .order-card:hover { border-color: var(--accent); background: var(--card-hover); }
    @keyframes fadeIn { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: translateY(0); } }
    .order-info h3 { font-size: 1rem; font-weight: 600; color: #fff; }
    .order-info p { font-size: 0.85rem; color: var(--muted); margin-top: 0.2rem; }
    .order-id { font-size: 0.75rem; color: #c084fc; font-weight: 700; margin-right: 0.4rem; }
    .price-pill {
      background: rgba(139, 92, 246, 0.16); color: #e9d5ff;
      padding: 0.4rem 0.8rem; border-radius: 8px; font-weight: 700; font-size: 0.95rem;
      border: 1px solid rgba(139, 92, 246, 0.3);
    }

    .json-box {
      margin-top: 1.5rem; background: #07050b; border: 1px solid var(--border);
      border-radius: 12px; padding: 1rem;
    }
    .json-box summary { cursor: pointer; font-size: 0.82rem; color: var(--muted); font-weight: 600; }
    pre {
      margin-top: 0.75rem; font-size: 0.78rem; color: #c4b5fd;
      overflow-x: auto; font-family: Consolas, monospace;
    }
    .toast {
      position: fixed; bottom: 20px; right: 20px; background: #7c3aed; color: #fff;
      padding: 0.8rem 1.3rem; border-radius: 10px; font-weight: 700; font-size: 0.88rem;
      box-shadow: 0 10px 25px rgba(0,0,0,0.5); opacity: 0; pointer-events: none; transition: opacity 0.3s;
      border: 1px solid #a78bfa;
    }
    .toast.show { opacity: 1; }
  </style>
</head>
<body>
  <div class="container">
    <header>
      <div class="brand">
        <div class="logo">💜</div>
        <div>
          <h1>Cafeteria Roxa API</h1>
          <p class="subtitle">Painel interativo conectado às rotas GET e POST em Java</p>
        </div>
      </div>
      <div class="badge"><span class="dot"></span> API Online • Porta 8083</div>
    </header>

    <div class="grid">
      <!-- Formulário POST -->
      <div class="panel">
        <h2><span class="method-tag post-tag">POST</span> Novo Pedido</h2>
        <p class="subtitle">Preencha para enviar um JSON à API</p>

        <form id="pedidoForm">
          <div class="form-group">
            <label for="cliente">Nome do Cliente</label>
            <input type="text" id="cliente" placeholder="Ex: Beatriz Lima" required />
          </div>

          <div class="form-group">
            <label for="bebida">Bebida Especial</label>
            <select id="bebida" onchange="atualizarPrecoSugerido()">
              <option value="Café Roxo Especial" data-preco="9.00">Café Roxo Especial (R$ 9,00)</option>
              <option value="Latte Violeta" data-preco="13.50">Latte Violeta (R$ 13,50)</option>
              <option value="Mocha Ametista" data-preco="16.00">Mocha Ametista (R$ 16,00)</option>
              <option value="Cappuccino Lavanda" data-preco="14.00">Cappuccino Lavanda (R$ 14,00)</option>
              <option value="Chocolate Quente Dark" data-preco="15.50">Chocolate Quente Dark (R$ 15,50)</option>
            </select>
          </div>

          <div class="form-group">
            <label for="preco">Preço (R$)</label>
            <input type="number" id="preco" step="0.01" value="9.00" required />
          </div>

          <button type="submit">Enviar Pedido (POST /pedidos)</button>
        </form>
      </div>

      <!-- Lista GET -->
      <div class="panel">
        <div class="list-header">
          <div>
            <h2><span class="method-tag get-tag">GET</span> Pedidos Registrados</h2>
            <p class="subtitle">Dados em tempo real de <code>/pedidos</code></p>
          </div>
          <button class="btn-refresh" onclick="carregarPedidos()">↻ Atualizar GET</button>
        </div>

        <div id="listaPedidos" class="orders-list"></div>

        <details class="json-box" open>
          <summary>Ver resposta JSON bruta da API</summary>
          <pre id="jsonRaw">Carregando...</pre>
        </details>
      </div>
    </div>
  </div>

  <div id="toast" class="toast">Pedido criado com sucesso via POST!</div>

  <script>
    function atualizarPrecoSugerido() {
      const select = document.getElementById('bebida');
      const preco = select.options[select.selectedIndex].getAttribute('data-preco');
      document.getElementById('preco').value = preco;
    }

    function mostrarToast(msg) {
      const t = document.getElementById('toast');
      t.textContent = msg;
      t.classList.add('show');
      setTimeout(() => t.classList.remove('show'), 2800);
    }

    async function carregarPedidos() {
      const res = await fetch('/pedidos');
      const dados = await res.json();

      document.getElementById('jsonRaw').textContent = JSON.stringify(dados, null, 2);

      const container = document.getElementById('listaPedidos');
      container.innerHTML = '';

      dados.slice().reverse().forEach(p => {
        const card = document.createElement('div');
        card.className = 'order-card';
        card.innerHTML = `
          <div class="order-info">
            <h3><span class="order-id">#${p.id}</span> ${p.bebida}</h3>
            <p>Cliente: <strong>${p.cliente}</strong></p>
          </div>
          <div class="price-pill">R$ ${Number(p.preco).toFixed(2).replace('.', ',')}</div>
        `;
        container.appendChild(card);
      });
    }

    document.getElementById('pedidoForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const payload = {
        cliente: document.getElementById('cliente').value,
        bebida: document.getElementById('bebida').value,
        preco: parseFloat(document.getElementById('preco').value)
      };

      const res = await fetch('/pedidos', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });

      if (res.ok) {
        document.getElementById('cliente').value = '';
        mostrarToast('Pedido adicionado com sucesso!');
        carregarPedidos();
      }
    });

    carregarPedidos();
  </script>
</body>
</html>
""";
            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    static class PedidoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String metodo = exchange.getRequestMethod();

            if ("GET".equalsIgnoreCase(metodo)) {
                handleGet(exchange);
            } else if ("POST".equalsIgnoreCase(metodo)) {
                handlePost(exchange);
            } else {
                enviarResposta(exchange, 405, "{\"erro\": \"Metodo nao permitido. Use GET ou POST.\"}");
            }
        }

        private void handleGet(HttpExchange exchange) throws IOException {
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < pedidos.size(); i++) {
                json.append(pedidos.get(i).toJson());
                if (i < pedidos.size() - 1) {
                    json.append(", ");
                }
            }
            json.append("]");
            enviarResposta(exchange, 200, json.toString());
        }

        private void handlePost(HttpExchange exchange) throws IOException {
            InputStream is = exchange.getRequestBody();
            String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);

            String cliente = extrairStringJson(body, "cliente");
            String bebida = extrairStringJson(body, "bebida");
            Double preco = extrairDoubleJson(body, "preco");

            if (cliente == null || cliente.isBlank() || bebida == null || bebida.isBlank() || preco == null) {
                enviarResposta(exchange, 400, "{\"erro\": \"Campos obrigatorios: cliente, bebida, preco\"}");
                return;
            }

            Pedido novo = new Pedido(proximoId++, cliente, bebida, preco);
            pedidos.add(novo);
            enviarResposta(exchange, 201, novo.toJson());
        }

        private void enviarResposta(HttpExchange exchange, int statusCode, String jsonResposta) throws IOException {
            byte[] bytes = jsonResposta.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }

        private String extrairStringJson(String json, String chave) {
            Pattern pattern = Pattern.compile("\"" + chave + "\"\\s*:\\s*\"([^\"]*)\"");
            Matcher matcher = pattern.matcher(json);
            return matcher.find() ? matcher.group(1) : null;
        }

        private Double extrairDoubleJson(String json, String chave) {
            Pattern pattern = Pattern.compile("\"" + chave + "\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
            Matcher matcher = pattern.matcher(json);
            return matcher.find() ? Double.parseDouble(matcher.group(1)) : null;
        }
    }
}
