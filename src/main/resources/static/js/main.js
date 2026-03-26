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

const promptModel = document.getElementById('promptModel');
const llmModel = document.getElementById('llmModel');
const topK = document.getElementById('topK');
const threshold = document.getElementById('threshold');
const userPrompt = document.getElementById('userPrompt');
const chunksBox = document.getElementById('chunksBox');
const aiResponse = document.getElementById('aiResponse');
const findChunksBtn = document.getElementById('findChunksBtn');
const runAiBtn = document.getElementById('runAiBtn');
const status = document.getElementById('status');

async function loadPromptsModels(){
  const models = await fetchJSON('/api/llm_models');
  promptModel.innerHTML = '';
  const noModelOpt = document.createElement('option');
  noModelOpt.value = "NoModel";
  noModelOpt.textContent = "No prompts model";
  promptModel.appendChild(noModelOpt);

  for(const m of models){
    const opt = document.createElement('option');
    opt.value = m;
    opt.textContent = m;
    promptModel.appendChild(opt);
  }
}

async function loadLLMModels(){
  const models = await fetchJSON('/api/llm_models');
  llmModel.innerHTML = '';
  for(const m of models){
    const opt = document.createElement('option');
    opt.value = m; opt.textContent = m;
    llmModel.appendChild(opt);
  }
}

runAiBtn.addEventListener('click', async () => {
  status.textContent = 'Running AI...'
  runAiBtn.disabled = true;
  chunksBox.textContent = '';
  aiResponse.textContent = '';
  const payload = {
    dbNames: getSelectedDatabases(),
    query: userPrompt.value,
    promptModel: promptModel.value,
    llmModel: llmModel.value,
    topK: parseInt(topK.value || '5'),
    threshold: parseFloat(threshold.value || '0.5')
  };
  try{
    const res = await postJSON('/api/run_ai', payload);
    chunksBox.textContent = (res.chunks || []).join('\n\n---\n\n');
    aiResponse.textContent = res.answer || '';
  }catch(err){
    alert('Error: ' + err.message);
  }
  status.textContent = ''
  runAiBtn.disabled = false;

});

(async function init(){
  await loadPromptsModels();
  await loadLLMModels();
})();

if (currentTheme === "light") {
    document.body.classList.add("light-theme");
    if (themeToggle) themeToggle.textContent = "☀️";
}

if (themeToggle) {
    themeToggle.addEventListener("click", () => {
        document.body.classList.toggle("light-theme");
        const isLight = document.body.classList.contains("light-theme");
        localStorage.setItem("theme", isLight ? "light" : "dark");
        themeToggle.textContent = isLight ? "☀️" : "🌙";
    });
}
