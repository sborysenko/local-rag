const dbSelect = document.getElementById('dbSelect');
const addBtn = document.getElementById('addDb');
const metaBox = document.getElementById('metaBox');
const selectedList = document.getElementById('selected-list');

async function loadVectorDBs(){
  const items = await fetchJSON('/api/dbs_list');
  dbSelect.innerHTML = '';
  for(const it of items){
    const opt = document.createElement('option');
    opt.value = it.name;
    opt.textContent = it.name;
    dbSelect.appendChild(opt);
  }
  const name = dbSelect.value;
  showSelectedMeta(name, items);
}

function showSelectedMeta(name, items){
  const it = items.find(x => x.name === name);
  if(it && it.meta){
    metaBox.textContent = JSON.stringify(it.meta, null, 2);
  } else {
    metaBox.textContent = 'No metadata found.';
  }
}

dbSelect.addEventListener('change', async () => {
  clearListSelection();
  const items = await fetchJSON('/api/vector_dbs');
  const name = dbSelect.value;

  showSelectedMeta(name, items);
});

selectedList.addEventListener('click', async (event) => {
    const target = event.target;

    // Case 1: Clicked on the remove button (the 'x' span)
    if (target.classList.contains('remove-btn')) {
        // Get the parent <li> and remove it
        if (target.parentElement.className == 'selected') {
            clearListSelection();
        }
        target.parentElement.remove();
    }
    // Case 2: Clicked on a list item (the <li> itself)
    else if (target.tagName === 'LI') {
        // Clear any existing selection
        clearListSelection();
        // Add 'selected' class to the clicked item
        target.classList.add('selected');
        // Update the metadata display with this item's info
        const items = await fetchJSON('/api/vector_dbs');
        const dbName = target.getAttribute('db-name');
        showSelectedMeta(dbName, items);
    }
});

const clearListSelection = () => {
    selectedList.querySelectorAll('li').forEach(item => {
        item.classList.remove('selected');
    });
    metaBox.textContent = '';
};

addBtn.addEventListener('click', () => {
    const name = dbSelect.value;

    // Check if the item is already in the list
    if (document.querySelector(`li[db-name="${name}"]`)) {
        alert('This database has already been added.');
        return;
    }

    // Create new list item
    const li = document.createElement('li');
    li.setAttribute('db-name', name);
    li.textContent = name;

    // Create remove button
    const removeBtn = document.createElement('span');
    removeBtn.className = 'remove-btn';
    removeBtn.textContent = '×'; // A nice 'x' character

    li.appendChild(removeBtn);
    selectedList.appendChild(li);
});

function getSelectedDatabases() {
    const selectedDatabases = [];
    selectedList.querySelectorAll('li').forEach(item => {
        const database = item.getAttribute('db-name'); // use item, not li
        if (database) {
            selectedDatabases.push(database);
        }
    });
    return selectedDatabases;
}

(async function init(){
  await loadVectorDBs();
})();
