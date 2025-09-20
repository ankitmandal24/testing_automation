import os
import re
import subprocess
import google.generativeai as genai
import tiktoken
import chromadb
from chromadb.utils.embedding_functions import EmbeddingFunction
import pandas as pd
import xml.etree.ElementTree as ET
from xml.dom import minidom

# === Configuration ===
GEMINI_API_KEY = ""  # Gemini API key

# === Initialize clients ===
genai.configure(api_key=GEMINI_API_KEY)

# Gemini embedding wrapper for Chroma
class GeminiEmbeddingFunction(EmbeddingFunction):
    def __init__(self, model="models/embedding-001"):
        self.model = model

    def __call__(self, input):
        if isinstance(input, str):
            input = [input]
        embeddings = []
        for text in input:
            result = genai.embed_content(model=self.model, content=text)
            embeddings.append(result["embedding"])
        return embeddings

embedding_func = GeminiEmbeddingFunction()
chroma_client = chromadb.PersistentClient(path="chroma_store")
collection = chroma_client.get_or_create_collection(name="codebase_large", embedding_function=embedding_func)

SUPPORTED_EXTENSIONS = [".java", ".js", ".py", ".html", ".css", ".xml", ".json", ".txt"]
IGNORED_DIRS = {"env", ".env", ".git", "__pycache__", "node_modules", "venv", ".venv"}

TEST_SAVE_PATH = "C:/Users/ankit/Desktop/javam/devtest/src/test/java/com/cases"
POM_PATH = "C:/Users/ankit/Desktop/javam/devtest/pom.xml"
RAG_DB_PATH = "chroma_testcases"


# === Helper Functions ===
def read_code_files(base_path):
    chunks = []
    base_path = os.path.abspath(base_path)
    print(f"📂 Scanning folder: {base_path}\n")

    for root, dirs, files in os.walk(base_path):
        dirs[:] = [d for d in dirs if d not in IGNORED_DIRS]

        for file in files:
            file_path = os.path.join(root, file)
            if any(file.lower().endswith(ext) for ext in SUPPORTED_EXTENSIONS):
                try:
                    with open(file_path, "r", encoding="utf-8", errors="ignore") as f:
                        content = f.read()
                        if content.strip():
                            file_chunks = chunk_code(content, file_path)
                            chunks.extend(file_chunks)
                            print(f"✅ {file_path} -> {len(file_chunks)} chunks")
                        else:
                            print(f"⚠️ Skipped empty file: {file_path}")
                except Exception as e:
                    print(f"❌ Error reading {file_path}: {e}")
            else:
                print(f"🟡 Skipped unsupported file: {file_path}")

    print(f"\n📦 Total chunks created: {len(chunks)}\n")
    return chunks

def chunk_code(text, source, max_tokens=300):
    enc = tiktoken.get_encoding("cl100k_base")
    tokens = enc.encode(text)

    if not tokens:
        print(f"⚠️ No tokens found in: {source}")
        return []

    chunks = []
    for i in range(0, len(tokens), max_tokens):
        sub_tokens = tokens[i:i+max_tokens]
        sub_text = enc.decode(sub_tokens)
        chunks.append({
            "id": f"{source}_{i}",
            "text": sub_text,
            "source": source
        })

    return chunks

def embed_codebase(directory, batch_size=500):
    chunks = read_code_files(directory)

    for i in range(0, len(chunks), batch_size):
        batch = chunks[i:i + batch_size]
        ids = [chunk["id"] for chunk in batch]
        docs = [chunk["text"] for chunk in batch]
        metas = [{"source": chunk["source"]} for chunk in batch]

        try:
            collection.add(documents=docs, metadatas=metas, ids=ids)
            print(f"✅ Embedded batch {i // batch_size + 1} with {len(batch)} chunks.")
        except Exception as e:
            print(f"❌ Failed to embed batch {i // batch_size + 1}: {e}")

    print(f"\n✅ Embedded {len(chunks)} chunks from the project.")

def retrieve_context(prompt, k=5):
    results = collection.query(query_texts=[prompt], n_results=k)
    contexts = [doc for doc in results["documents"][0]]
    return "\n\n".join(contexts)

def get_java_code_with_context(prompt, context):
    messages = [
        {
            "role": "system",
            "content": "You're a Senior Selenium QA Automation Engineer working with Java and had a knowledge of how to use proper Exception handling. Create a robust, self-contained test script in a single Java class file that follows the Page Object Model (POM) and uses Page Factory for element initialization. Include a constructor for initializing web elements with PageFactory.initElements, and structure the test using @BeforeClass, @Test, and @AfterClass annotations. The script should integrate Extent Reports, setting up ExtentHtmlReporter, ExtentReports, and ExtentTest, and attach a screenshot to the report if a test case fails using TakesScreenshot. Use ChromeDriver with the path correctly set as C:\\WebDriver\\bin\\chromedriver.exe, and ensure the test automatically retrieves and loads the appropriate URL based on the scenario. Implement test cases for valid, invalid, and null inputs—ensuring valid cases pass and invalid/null cases are handled gracefully with assertions and logging. Include all necessary import statements at the beginning and handle exceptions properly to prevent the script from breaking. Follow best practices for synchronization (like WebDriverWait to load elements before), code readability, and maintainability. Use a real test scenario functionality, and empty fields, logging each step clearly in Extent Reports and ensuring meaningful feedback is provided for each case."
        },
        {
            "role": "user",
            "content": f"""You are a professional Java developer.
Below is the project context from the codebase:

{context}

Based on this, generate ONLY the Selenium version 4 and TestNG Java test code to test the following requirement and make sure there should only be one public class in each file:
{prompt}
Include comments but no explanations or markdown."""
        }
    ]

    # Convert messages into a single Gemini prompt string
    full_prompt = "\n\n".join([f"{m['role'].upper()}: {m['content']}" for m in messages])

    # Call Gemini
    model = genai.GenerativeModel("gemini-1.5-flash")
    response = model.generate_content(full_prompt)

    return response.text



def clean_java_code(code):
    code = re.sub(r"```[a-zA-Z]*", "", code).replace("```", "").strip()
    return code.strip()

def extract_class_name(code: str) -> str:
    match = re.search(r"public\s+class\s+(\w+)", code)
    return match.group(1) if match else "TestMain"

def save_java_test_file(code, file_name=None):
    cleaned_code = clean_java_code(code)

    if not file_name:
        file_name = extract_class_name(cleaned_code)

    java_file = os.path.join(TEST_SAVE_PATH, f"{file_name}.java")

    with open(java_file, "w", encoding="utf-8") as f:
        f.write(cleaned_code)

    print(f"✅ Test file saved: {java_file}")
