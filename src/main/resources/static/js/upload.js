async function fetchJSON(url){
  const res = await fetch(url);
  if(!res.ok) throw new Error(await res.text());
  return res.json();
}

const themeToggle = document.getElementById("themeToggle");
const currentTheme = localStorage.getItem("theme") || "dark";

const fileInput = document.getElementById('file');
const fileChooser = document.getElementById('fileChooser');
const mode = document.getElementById('mode');
const engine = document.getElementById('engine');
const model = document.getElementById('model');
const chunkAlgo = document.getElementById('chunkAlgo');
const chunkSize = document.getElementById('chunkSize');
const chunkOverlap = document.getElementById('chunkOverlap');
const documentName = document.getElementById('documentName');
const dbName = document.getElementById('dbName');
const previewBtn = document.getElementById('previewBtn');
const uploadBtn = document.getElementById('uploadBtn');
const uploadStatus = document.getElementById('uploadStatus');
const chunkStatus = document.getElementById('chunksStatus');
const previewArea = document.getElementById('chunksPreview');
const fileListEl = document.getElementById('fileList');

let selectedFiles = [];

async function loadModels(){
  const m = await fetchJSON('/api/models?engine=' + encodeURIComponent(engine.value));
  model.innerHTML = '';
  for(const name of m){
    const opt = document.createElement('option');
    opt.value = name; opt.textContent = name;
    model.appendChild(opt);
  }
}

engine.addEventListener('change', loadModels);

fileChooser.addEventListener('click', () => fileInput.click())

fileInput.addEventListener('change', () => {
  const newFiles = Array.from(fileInput.files);

  // Filter out files that are already in selectedFiles
  const uniqueNewFiles = newFiles.filter(newFile => {
    return !selectedFiles.some(existingFile =>
      existingFile.name === newFile.name &&
      existingFile.size === newFile.size &&
      existingFile.lastModified === newFile.lastModified
    );
  });

  selectedFiles = [...selectedFiles, ...uniqueNewFiles];
  renderFileList();
});

async function renderFileList() {
    const models = await fetchJSON('/api/chunkers');

    fileListEl.innerHTML = '';
    selectedFiles.forEach((file, index) => {
        const li = document.createElement("li");
        li.className = "card file-item";

        // === Grid container ===
        const div = document.createElement("div");
        div.className = "file-item-grid";

        const fileNameLabel = document.createElement('label');
        fileNameLabel.className = 'grid-space';
        fileNameLabel.textContent = 'File name:';
        fileNameLabel.htmlFor = 'fileName' + index;

        const fileNameSpan = document.createElement('span');
        fileNameSpan.className = 'grid-space';
        fileNameSpan.id = 'fileName' + index;
        fileNameSpan.textContent = file.name;

        const chunkSelectLabel = document.createElement('label');
        chunkSelectLabel.className = 'grid-space';
        chunkSelectLabel.textContent = 'Chunking:';
        chunkSelectLabel.htmlFor = 'chunkSelect' + index;

        const chunkSelect = document.createElement('select');
        chunkSelect.id = 'chunkSelect' + index;
        chunkSelect.innerHTML = '';
        for(const name of models){
            const opt = document.createElement('option');
            opt.value = name;
            opt.textContent = name;
            chunkSelect.appendChild(opt);
        }

        const documentNameLabel = document.createElement('label');
        documentNameLabel.className = 'grid-space';
        documentNameLabel.textContent = 'Document name:';
        documentNameLabel.htmlFor = 'documentName' + index;

        const documentNameInput = document.createElement('input');
        documentNameInput.type = 'text';
        documentNameInput.placeholder = 'Document name';
        documentNameInput.id = 'documentName' + index;

        const sizeLabel = document.createElement('label');
        sizeLabel.className = 'grid-space';
        sizeLabel.textContent = 'Chunk size:';
        sizeLabel.htmlFor = 'sizeText' + index;

        const sizeText = document.createElement('input');
        sizeText.type = 'number';
        sizeText.id = 'sizeText' + index;
        sizeText.textContent = 1000;

        div.appendChild(fileNameLabel);
        div.appendChild(fileNameSpan);
        div.appendChild(chunkSelectLabel);
        div.appendChild(chunkSelect);
        div.appendChild(documentNameLabel);
        div.appendChild(documentNameInput);
        div.appendChild(sizeLabel);
        div.appendChild(sizeText);

        const removeBtn = document.createElement('button');
        removeBtn.textContent = "❌";
        removeBtn.className = "remove-btn"
        removeBtn.addEventListener('click', () => {
            selectedFiles.splice(index, 1);
            renderFileList();
        });

        // Add everything into <li>
        li.appendChild(div);
        li.appendChild(removeBtn);
        fileListEl.appendChild(li);
  });
}

function collectDocumentNames() {
  const inputs = document.querySelectorAll('.doc-name-input');
  return Array.from(inputs).map(inp => inp.value.trim());
}

uploadBtn.addEventListener('click', async () => {
  if(!fileInput.files.length){
    alert('Choose at least one file first');
    return;
  }
  uploadStatus.textContent = 'Uploading and indexing...';
  const form = new FormData();

  selectedFiles.forEach(f => form.append('files', f));
  // Collect per-file metadata into a single JSON array
  const fileInfos = selectedFiles.map((file, index) => {
    const docInput = document.getElementById('documentName' + index);
    const chunkSelect = document.getElementById('chunkSelect' + index);
    const sizeInput = document.getElementById('sizeText' + index);

    return {
      fileName: file.name,
      documentName: docInput?.value.trim() || file.name,
      chunker: chunkSelect?.value || '',
      chunkSize: sizeInput?.value || ''
    };
  });
  form.append('filesInfo', JSON.stringify(fileInfos));
  form.append('mode', mode.value);
  form.append('engine', engine.value);
  form.append('model', model.value);
  form.append('dbName', dbName.value);

  try{
    const res = await fetch('/api/upload', { method: 'POST', body: form });
    if(!res.ok){ throw new Error(await res.text()); }
    const data = await res.json();
    uploadStatus.textContent = 'Done! Redirecting...';
  }catch(err){
    uploadStatus.textContent = 'Error: ' + err.message;
  }
});

previewBtn.addEventListener('click', async () => {
  if(!fileInput.files.length){
    alert('Choose at least one file first');
    return;
  }
  chunksStatus.textContent = 'Splitting into chunks...';
  const form = new FormData();

  // Always send the raw files
  selectedFiles.forEach(file => {
    form.append('files', file);
  });

  // Collect per-file metadata into a single JSON array
  const fileInfos = selectedFiles.map((file, index) => {
    const docInput = document.getElementById('documentName' + index);
    const chunkSelect = document.getElementById('chunkSelect' + index);
    const sizeInput = document.getElementById('sizeText' + index);

    return {
      fileName: file.name,
      documentName: docInput?.value.trim() || file.name,
      chunker: chunkSelect?.value || '',
      chunkSize: sizeInput?.value || ''
    };
  });
  form.append('filesInfo', JSON.stringify(fileInfos));

  try{
    previewArea.textContent = '';
    const res = await fetch('/api/preview_chunks', { method: 'POST', body: form });
    if(!res.ok){ throw new Error(await res.text()); }
    const data = await res.json();
    previewArea.textContent = data.chunks;
    chunksStatus.textContent = '';
  }catch(err){
    chunksStatus.textContent = 'Error: ' + err.message;
  }
});

(async function init(){
  await loadModels();
})();

if (currentTheme === "light") {
    document.body.classList.add("light-theme");
    if (themeToggle) themeToggle.textContent = "☀️";
}
