async function fetchJSON(url){
  const res = await fetch(url);
  if(!res.ok) throw new Error(await res.text());
  return res.json();
}

async function postJSON(url, data){
  const res = await fetch(url, { method:'POST', headers:{'Content-Type':'application/json'}, body: JSON.stringify(data)});
  if(!res.ok) throw new Error(await res.text());
  return res.json();
}

const themeToggle = document.getElementById("themeToggle");
const currentTheme = localStorage.getItem("theme") || "dark";

const chunkingModel = document.getElementById('chunkingModel');
const topK = document.getElementById('topK');
const threshold = document.getElementById('threshold');
const userPrompt = document.getElementById('userPrompt');
const promptsBox = document.getElementById('promptsBox');
const chunksBox = document.getElementById('chunksBox');
const promptsBtn = document.getElementById('promptsBtn');
const findChunksBtn = document.getElementById('findChunksBtn');
const status = document.getElementById('status');

async function loadPromptsModels(){
  const models = await fetchJSON('/api/llm_models');
  chunkingModel.innerHTML = '';
  const noModelOpt = document.createElement('option');
    noModelOpt.value = "NoModel";
    noModelOpt.textContent = "No prompts model";
    chunkingModel.appendChild(noModelOpt);

  for(const m of models){
    const opt = document.createElement('option');
    opt.value = m;
    opt.textContent = m;
    chunkingModel.appendChild(opt);
  }
}

promptsBtn.addEventListener('click', async () => {
  status.textContent = 'Building prompts...'
  promptsBox.textContent = '';
  chunksBox.textContent = '';
  const payload = {
    query: userPrompt.value,
    chunkingModel:chunkingModel.value
  };
  try{
    const res = await postJSON('/api/find_prompts', payload);
    promptsBox.textContent = (res.prompts || []).join('\n\n---\n\n');
  }catch(err){
    alert('Error: ' + err.message);
  }
  status.textContent = '';
});

findChunksBtn.addEventListener('click', async () => {
  status.textContent = 'Finding chunks...'
  promptsBox.textContent = '';
  chunksBox.textContent = '';
  const payload = {
    dbNames: getSelectedDatabases(),
    query: userPrompt.value,
    topK: parseInt(topK.value || '5'),
    chunkingModel: chunkingModel.value,
    threshold: parseFloat(threshold.value || '0.5')
  };
  try{
    const res = await postJSON('/api/find_chunks', payload);
    promptsBox.textContent = (res.prompts || []).join('\n\n---\n\n');
    chunksBox.textContent = (res.chunks || []).join('\n\n---\n\n');
  }catch(err){
    alert('Error: ' + err.message);
  }
  status.textContent = '';
});

(async function init(){
  await loadPromptsModels();
})();

if (currentTheme === "light") {
    document.body.classList.add("light-theme");
    if (themeToggle) themeToggle.textContent = "☀️";
}