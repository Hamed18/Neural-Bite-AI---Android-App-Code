# Neural Bite 🍎🤖

**Neural Bite** is a modern Android application that combines Core Architecture of RAG and Computer Vision with advanced AI chat to help users to get personalized and medical evidence based nutritional advice and assess food quality inspection.

# Author Details
Name: Mohammod Hamed Hasan
Email: hamedhasan.dev@gmail.com
LinkedIn: https://www.linkedin.com/in/devhamed/

---

## 🚀 Key Features

### 1. Personal AI Nutritionist (RAG)
An intelligent, contextual chat assistant powered by **Retrieval-Augmented Generation**.
- **Context-Aware:** The AI knows your scan results and your health profile.
- **Verified Advice:** Uses a local nutritional knowledge base to provide grounded, safe suggestions.
- **Guided Health Intake:** Remembers your age, gender, and health conditions for tailored planning.

### 2. AI Freshness Scanner
Analyze the quality of fruits (Apples, Bananas, Grapes, Mangoes, and Oranges) in real-time.
- **Multi-task Detection:** Identifies fruit type and quality condition (Fresh, Rotten, or Formalin-mixed).
- **AI Attention Maps:** Visualize exactly where the AI detected quality issues using an integrated heatmap.
- **Smart Diagnostics:** Real-time feedback on image quality (lighting, blur, etc.) to ensure accurate results.

### 3. Modern Design
- Built with **Jetpack Compose** & **Material 3**.
- Seamless **Light/Dark mode** support.
- Fluid animations and a "Fresh Green" aesthetic.

## 🛠 Tech Stack

- **UI:** Jetpack Compose, Material 3
- **ML:** TensorFlow Lite (Computer Vision)
- **RAG:** Hugging Face Inference API (LLM & Embeddings)
- **Storage:** Room Database (Local profiles/history)
- **Architecture:** MVVM with Manual Dependency Injection
- **Networking:** Retrofit & OkHttp

## 📐 Architecture

Neural Bite follows a structured **MVVM** pattern to keep code clean and testable.

```mermaid
graph TD
    classDef ui fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#000000;
    classDef vm fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#000000;
    classDef engine fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#000000;
    classDef data fill:#F3E5F5,stroke:#7B1FA2,stroke-width:2px,color:#000000;
    classDef remote fill:#FFEBEE,stroke:#C62828,stroke-width:2px,color:#000000;

    subgraph "UI LAYER"
        HS[HomeScreen]:::ui
        CSR[ChatScreenRag]:::ui
    end

    subgraph "VIEWMODEL LAYER"
        CVM[ChatViewModel]:::vm
    end

    subgraph "ENGINE LAYER"
        RE[RAG Engine]:::engine
        IC[Image Classifier]:::engine
    end

    subgraph "DATA LAYER"
        RDB[(Room Database)]:::data
        TFL[[TFLite Model]]:::data
        HF[Hugging Face API]:::remote
    end

    HS --> CVM
    CSR --> CVM
    CVM --> RE
    CVM --> RDB
    RE --> HF
    HS --> IC
    IC --> TFL
```

## 📦 Setup Instructions

### 1. Prerequisites
- Android Studio Ladybug (or newer)
- A Hugging Face API Token (Free tier works!)

### 2. Configuration
To enable the AI Nutritionist, you need to add your Hugging Face API token:
1. Open `app/src/main/java/com/example/neuralbitev3/nutritionist/AppContainer.kt`.
2. Find the line: `private val hfToken = "YOUR_HF_TOKEN_HERE"`.
3. Replace `"YOUR_HF_TOKEN_HERE"` with your actual API token.

### 3. Build
- Sync Gradle and run the project on an emulator (API 29+) or a real device.

## 🛡 Security Note
Sensitive API tokens have been removed from this repository for safety. Always use environment variables or `local.properties` for production secrets.

---
*Created with ❤️ for a healthier future.*
"# Neural-Bite-AI---Android-App-Code" 
