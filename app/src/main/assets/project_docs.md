# Neural Bite - Full Project Documentation & Technical Specification

## 1. Project Overview
**Neural Bite** is an advanced AI-driven nutritional health assistant. It combines **Computer Vision** for food quality assessment with **Retrieval-Augmented Generation (RAG)** for personalized dietary guidance.

---

## 2. Core Systems: How They Work

### A. AI Food Classifier (Computer Vision)
The scanner uses a custom-trained **TensorFlow Lite (TFLite)** model to perform multi-task classification.

*   **Input Pipeline:** Images are captured/uploaded and resized to **384x384**. We apply **Image Normalization** (Mean: [0.485, 0.456, 0.406], Std: [0.229, 0.224, 0.225]) to match standard AI training parameters.
*   **The Inference Engine (`ImageClassifier.kt`):**
    *   **Layer 1 (Quality Check):** Before AI analysis, a "Luminance and Blur Check" is performed using Laplacian Variance to ensure the image is well-lit and sharp.
    *   **Layer 2 (Model Processing):** The model produces three outputs:
        1.  **Fruit Logits:** Identifies the type of fruit (Apple, Banana, etc.).
        2.  **Condition Logits:** Detects quality (Fresh, Rotten, Formalin-mixed).
        3.  **Attention Map:** A 14x14 grid showing the specific pixels the AI focused on.
*   **AI Heatmap Generation:** We use **Jet-Colormap Blending** to overlay the 14x14 attention grid onto the original image, highlighting exactly where the "Rot" or "Chemical sheen" was detected.

### B. Personal AI Nutritionist (RAG System)
The "AI Nutritionist" uses **Retrieval-Augmented Generation (RAG)** to provide authoritative advice without "hallucinating" (making up facts).

*   **Step 1: Local Knowledge Store:** We store nutritional data and food safety guidelines in a local vector-ready JSON format (`knowledge_vectors.json`).
*   **Step 2: Vector Search:** When you ask a question, the app generates a "Semantic Embedding" of your query using the **Hugging Face Inference API**.
*   **Step 3: Retrieval:** It compares your query's embedding against the local knowledge store to find the most relevant facts.
*   **Step 4: Augmented Generation:** The retrieved facts + your user profile (Age, Disease history) + your current fruit scan result are sent to a Large Language Model (Mistral/Llama via Hugging Face) to generate a customized response.

---

## 3. App Architecture

The project follows the **MVVM (Model-View-ViewModel)** architectural pattern.

### Visual Architecture Diagram
(View this in Android Studio's Markdown Preview for a visual flowchart)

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

*   **UI Layer (Jetpack Compose):** Handles the state-driven UI. Screens are built as Composables that react to state changes in the ViewModels.
*   **ViewModel Layer:** Manages screen-specific logic. It handles the `ChatViewModel` (RAG state machine) and the classification coroutines.
*   **Data Layer (Repository/DAO):**
    *   **Room Database:** Persists User Profiles and Chat History locally.
    *   **Assets:** Stores the TFLite model, class mappings, and the local knowledge base.
*   **Dependency Injection (`AppContainer.kt`):** A manual DI implementation that provides singletons for the database, RAG engine, and ViewModels, ensuring a decoupled and testable codebase.

---

## 4. How to Use the App

### Step 1: Quality Scan
1.  Open the app and select your fruit type from the dropdown (e.g., "Apple").
2.  Tap the **Camera** or **Gallery** button to provide an image.
3.  Tap **ANALYZE QUALITY**.
4.  Review the **Result Card**:
    *   **Scan Diagnostics:** See the exact probability percentage.
    *   **Evidence Log:** Read technical reasons for the AI's decision.
    *   **Attention Map:** View the heatmap highlighting anomalies.

### Step 2: AI Nutritionist
1.  Tap the **Personal AI Nutritionist** card on the home screen.
2.  **Guided Intake:** If it's your first time, the AI will ask for your age, gender, and health conditions (e.g., "Diabetes") to store in your profile.
3.  **Chat:** Ask questions like "How should I store this rotten apple to prevent spread?" or "Is a formalin-mixed orange safe to eat?"
4.  The AI will use your profile and its internal knowledge base to give you a medically-informed plan.

---

## 5. Development Details (How it was made)

*   **UI/UX:** Built entirely with **Jetpack Compose 1.7+** and **Material 3**. The theme is customized with a `FreshGreen` palette and supports dynamic Light/Dark modes.
*   **Concurrency:** Utilizes **Kotlin Coroutines** and **Flow** for smooth background processing of images and API calls, keeping the UI responsive.
*   **Networking:** Uses **Retrofit** and **OkHttp** with an interceptor for Hugging Face API authentication.
*   **Build System:** Configured with **Gradle Kotlin DSL** and **KSP (Kotlin Symbol Processing)** for Room database compilation.

---
*Document Version: 1.1.0*
*Last Updated: ${java.time.LocalDate.now()}*
