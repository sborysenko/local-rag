const items = [
  {
    database: "DB1",
    prompts_model: "PromptA",
    llm_model: "LLM-X",
    text: "This is hidden text for DB1.",
    details: { id: 1, type: "primary", created: "2023-09-01" }
  },
  {
    database: "DB2",
    prompts_model: "PromptB",
    llm_model: "LLM-Y",
    text: "This is hidden text for DB2.",
    details: { id: 2, type: "secondary", created: "2023-10-01" }
  }
];

const itemList = document.getElementById("itemList");
const textArea = document.getElementById("textArea");

items.forEach((item, idx) => {
  const div = document.createElement("div");
  div.className = "item";

  div.innerHTML = `
    <h3>${item.database}</h3>
    <p><b>Prompts:</b> ${item.prompts_model}</p>
    <p><b>LLM:</b> ${item.llm_model}</p>
    <button onclick="showText(${idx})">Select</button>
    <button onclick="showDetails(${idx})">Details</button>
  `;

  itemList.appendChild(div);
});

function showText(index) {
  textArea.value = items[index].text;
}

function showDetails(index) {
  const jsonStr = encodeURIComponent(JSON.stringify(items[index].details, null, 2));
  window.open(`details.html?data=${jsonStr}`, "_blank");
}
