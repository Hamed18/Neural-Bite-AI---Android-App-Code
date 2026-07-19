# Neural Bite - Visual Architecture Diagram

This diagram uses **Mermaid** syntax. You can view it visually by opening this file in **Android Studio's Markdown Preview** (click the "Split" or "Preview" icon in the top right of the editor).

```mermaid
graph TD
    %% Styling
    classDef ui fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#000000;
    classDef vm fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#000000;
    classDef engine fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#000000;
    classDef data fill:#F3E5F5,stroke:#7B1FA2,stroke-width:2px,color:#000000;
    classDef remote fill:#FFEBEE,stroke:#C62828,stroke-width:2px,color:#000000;

    subgraph "UI LAYER (Jetpack Compose)"
        HS[HomeScreen]:::ui
        CSR[ChatScreenRag]:::ui
        RC[ResultCard]:::ui
    end

    subgraph "VIEWMODEL LAYER (MVVM)"
        HVM[HomeScreen Logic]:::vm
        CVM[ChatViewModel]:::vm
    end

    subgraph "DOMAIN / ENGINE LAYER"
        RE[RAG Engine]:::engine
        IC[Image Classifier]:::engine
    end

    subgraph "DATA LAYER (Local)"
        RDB[(Room Database)]:::data
        TFL[[TFLite Model]]:::data
        KB[JSON Vector Store]:::data
    end

    subgraph "DATA LAYER (Remote)"
        HF[Hugging Face API]:::remote
    end

    %% Interactions
    HS <--> HVM
    CSR <--> CVM
    RC --- HS

    HVM --> IC
    CVM --> RE
    CVM <--> RDB

    IC --> TFL
    RE --> KB
    RE <--> HF

    %% Specific Flow Labeling
    RE -.->|Vector Search| KB
    RE -.->|LLM & Embeddings| HF
```

## Architecture Summary
1.  **UI Layer:** Reacts to state from ViewModels. `ResultCard` is a shared component for displaying analysis.
2.  **ViewModel Layer:** Holds the business logic and maintains UI state. Communicates with the Engine layer via Coroutines.
3.  **Engine Layer:** Contains the heavy-lifting logic (TFLite Inference and RAG search logic).
4.  **Data Layer:** Handles all I/O, including local persistence (Room), asset reading (TFLite/JSON), and remote API calls (Hugging Face).
