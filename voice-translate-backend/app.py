from flask import Flask, request, jsonify
from deep_translator import GoogleTranslator
from flask_cors import CORS
import os

app = Flask(__name__)
CORS(app)   # Cho phép Android Studio (emulator) kết nối

PORT = int(os.getenv("PORT", 5001))

# ─────────────────────────────────────────────────────────────
# Endpoint chính – HOÀN TOÀN khớp với Retrofit + curl bạn dùng
# ─────────────────────────────────────────────────────────────
@app.route('/translate', methods=['POST'])
def translate():
    try:
        q = request.form.get('q', '').strip()
        source = request.form.get('source', 'auto')
        target = request.form.get('target', 'en')

        if not q:
            return jsonify({"error": "Văn bản trống"}), 400

        translator = GoogleTranslator(source=source, target=target)
        translated = translator.translate(q)

        # Trả về đúng format mà TranslateResponse.java mong đợi
        response = {
            "translatedText": translated,
            "detectedLanguage": {
                "language": source if source != "auto" else "vi",   # giả lập detect
                "confidence": 0.98
            }
        }
        print(f"✅ Dịch: {source} → {target} | {q[:50]}... → {translated[:50]}...")
        return jsonify(response)

    except Exception as e:
        return jsonify({"error": str(e)}), 500


# ─────────────────────────────────────────────────────────────
# Endpoint /languages – dùng cho testConnection() trong Java
# ─────────────────────────────────────────────────────────────
@app.route('/languages', methods=['GET'])
def languages():
    langs = [
        {"code": "en", "name": "English"},
        {"code": "vi", "name": "Vietnamese"},
        {"code": "es", "name": "Spanish"},
        {"code": "fr", "name": "French"},
        {"code": "de", "name": "German"},
        {"code": "ja", "name": "Japanese"},
        {"code": "ko", "name": "Korean"},
        {"code": "zh", "name": "Chinese"},
        {"code": "auto", "name": "Auto Detect"}
    ]
    return jsonify(langs)


# Health check
@app.route('/')
def home():
    return jsonify({
        "status": "ok",
        "message": "🚀 LibreTranslate-compatible API đang chạy trên port " + str(PORT),
        "docs": "/translate (POST) | /languages (GET)"
    })


if __name__ == '__main__':
    print(f"🌐 Server đang chạy tại → http://0.0.0.0:{PORT}")
    print("📱 Emulator dùng: http://10.0.2.2:5001")
    print("📱 Điện thoại thật dùng: http://YOUR_PC_IP:5000")
    app.run(host='0.0.0.0', port=PORT, debug=True)