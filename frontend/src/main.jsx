import React, {useEffect, useState} from 'react';
import {createRoot} from 'react-dom/client';
import {request} from './api.js';
import {identity, signIn} from './auth.js';
import './style.css';

const states = ['DISPONIBLE', 'RUPTURE', 'PRODUCTION', 'ABANDON'];
const transitions = {
  CREEE: ['ACTIVEE', 'ABANDONNEE'], ACTIVEE: ['EN_PREPARATION', 'ABANDONNEE'],
  EN_PREPARATION: ['EXPEDIEE', 'ABANDONNEE'], EXPEDIEE: ['LIVREE']
};
const labels = {
  CREEE:'Créée', ACTIVEE:'Activée', ABANDONNEE:'Abandonnée', EN_PREPARATION:'En préparation',
  EXPEDIEE:'Expédiée', LIVREE:'Livrée', DISPONIBLE:'Disponible', RUPTURE:'Rupture',
  PRODUCTION:'Production', ABANDON:'Abandon'
};
const links = [['orders','Commandes'], ['customers','Clients'], ['categories','Catégories'],
  ['products','Produits'], ['analytics','Analyse']];
const customerFields = [['nom','Nom'],['adresse','Adresse'],['email','Adresse e-mail','email'],
  ['telephone','Téléphone','tel']];
const categoryFields = [['nom','Nom'],['description','Description']];
const productFields = [['nom','Nom'],['prix','Prix','number','.01'],['stock','Stock','number','1']];
const resources = {customers:customerFields, categories:categoryFields, products:productFields};
const format = new Intl.NumberFormat('fr-FR', {minimumFractionDigits: 2, maximumFractionDigits: 2});
const shortTime = new Intl.DateTimeFormat('fr-FR', {hour:'2-digit', minute:'2-digit', second:'2-digit'});
const currency = n => format.format(n);
const pathFor = tab => tab === 'analytics' ? '/analytics/orders' : '/' + tab;

function Input({field, value = ''}) {
  const [name, title, type = 'text', step] = field;
  return <label>{title}<input name={name} type={type} step={step}
    min={type === 'number' ? 0 : undefined} defaultValue={value} required /></label>;
}

function Select({name, label, options, value = ''}) {
  return <label>{label}<select name={name} defaultValue={value} required>
    <option value="" disabled>Sélectionner</option>
    {options.map(([id, caption]) => <option key={id} value={id}>{caption}</option>)}
  </select></label>;
}

function CatalogForm({tab, editing, categories, save, pending, cancel}) {
  function submit(event) {
    event.preventDefault();
    const payload = Object.fromEntries(new FormData(event.currentTarget));
    if (tab === 'products') {
      payload.prix = Number(payload.prix);
      payload.stock = Number(payload.stock);
    }
    save('/' + tab + (editing ? '/' + editing.id : ''), editing ? 'PATCH' : 'POST', payload, Boolean(editing));
  }
  return <form onSubmit={submit}>
    {resources[tab].map(field => <Input key={field[0]} field={field} value={editing?.[field[0]]} />)}
    {tab === 'products' && <>
      <Select name="categoryId" label="Catégorie" options={categories.map(x => [x.id,x.nom])} value={editing?.categoryId} />
      <Select name="etat" label="État" options={states.map(s => [s,labels[s]])} value={editing?.etat} />
    </>}
    <div className="actions"><button disabled={pending}>Enregistrer</button>
      {editing && <button type="button" className="secondary" onClick={cancel}>Annuler</button>}
    </div>
  </form>;
}

function OrderForm({customers, products, save, pending}) {
  const [lines, setLines] = useState([crypto.randomUUID()]);
  function submit(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    save('/orders', 'POST', {
      customerId: form.get('customerId'), dateLivraison: form.get('dateLivraison'),
      adresseLivraison: form.get('adresseLivraison'),
      lignes: lines.map(id => ({productId:form.get(id+'product'),
        quantite:Number(form.get(id+'qty')), remise:Number(form.get(id+'discount'))/100}))
    });
  }
  return <form onSubmit={submit}>
    <Select name="customerId" label="Client" options={customers.map(x => [x.id,x.nom])} />
    <Input field={['adresseLivraison','Adresse de livraison']} />
    <Input field={['dateLivraison','Date de livraison','date']} />
    {lines.map((id, index) => <fieldset key={id}>
      <legend>Produit {index + 1}</legend>
      <Select name={id+'product'} label="Produit" options={products.filter(x=>x.etat==='DISPONIBLE')
        .map(x => [x.id, x.nom + ' · ' + currency(x.prix)])} />
      <div className="fields">
        <label>Quantité<input name={id+'qty'} type="number" min="1" defaultValue="1" required /></label>
        <label>Remise (%)<input name={id+'discount'} type="number" min="0" max="100" step=".01"
          defaultValue="0" required /></label>
      </div>
      {lines.length > 1 && <button className="secondary" type="button"
        onClick={() => setLines(lines.filter(key => id !== key))}>Retirer</button>}
    </fieldset>)}
    <div className="actions"><button type="button" className="secondary"
      onClick={() => setLines([...lines, crypto.randomUUID()])}>Ajouter une ligne</button>
      <button disabled={pending || customers.length === 0 || !products.some(x=>x.etat==='DISPONIBLE')}>
        Créer la commande</button></div>
  </form>;
}

function Orders({rows, customers, products, save, pending}) {
  return <div className="records">{rows.map(order => <article className="record" key={order.id}>
    <div className="record-head"><div><h3>{customers.find(x=>x.id===order.customerId)?.nom ?? order.customerId}</h3>
      <small>{order.id}</small></div><span className="status">{labels[order.statut]}</span></div>
    <p>Livraison le {order.dateLivraison} · {order.adresseLivraison}</p>
    <ul>{order.lignes.map(x => <li key={x.id}>
      {products.find(p=>p.id===x.productId)?.nom ?? x.productId} × {x.quantite} · {currency(x.prixUnitaire)} / unité
      {Number(x.remise) > 0 && ' · remise ' + (Number(x.remise)*100).toFixed(2) + ' %'}
    </li>)}</ul>
    <div className="record-head"><strong>Total · {currency(order.total)}</strong>
      <div className="actions">{(transitions[order.statut] ?? []).map(status =>
        <button key={status} disabled={pending} className="secondary" onClick={() =>
          save('/orders/'+order.id+'/status','PATCH',{status},true)}>{labels[status]}</button>)}</div></div>
  </article>)}</div>;
}

function Catalog({tab, rows, categories, edit}) {
  return <div className="records">{rows.map(row => <article className="record" key={row.id}>
    <div className="record-head"><h3>{row.nom}</h3>
      <button className="secondary" onClick={() => edit(row)}>Modifier</button></div>
    {tab === 'categories' && <p>{row.description}</p>}
    {tab === 'customers' && <p>{row.email} · {row.telephone}<br/>{row.adresse}</p>}
    {tab === 'products' && <p>{categories.find(x=>x.id===row.categoryId)?.nom ?? row.categoryId}
      {' · '}{currency(row.prix)}{' · '}{row.stock} en stock{' · '}{labels[row.etat]}</p>}
  </article>)}</div>;
}

function Analytics({rows}) {
  return <table><thead><tr><th>Fenêtre</th><th>Commandes</th><th>Montant</th></tr></thead>
    <tbody>{rows.map(x=><tr key={x.start}>
      <td>{shortTime.format(new Date(x.start))} – {shortTime.format(new Date(x.end))}</td>
      <td>{x.count}</td><td>{currency(x.total)}</td></tr>)}</tbody></table>;
}

function App() {
  const [tab, setTab] = useState('orders');
  const [values, setValues] = useState({});
  const [editing, setEditing] = useState(null);
  const [pending, setPending] = useState(false);
  const [notice, setNotice] = useState('');
  const [problem, setProblem] = useState('');
  const [formKey, resetForm] = useState(0);

  async function refresh(view, quiet = false) {
    const expected = view === 'orders' ? [view,'customers','products']
      : view === 'products' ? [view,'categories'] : [view];
    const updates = await Promise.allSettled(expected.map(key => request(pathFor(key))));
    setValues(current => ({...current, ...Object.fromEntries(expected.flatMap((key, i) =>
      updates[i].status === 'fulfilled' ? [[key, updates[i].value]] : []))}));
    if (!quiet) setProblem(updates.find(x=>x.status==='rejected')?.reason.message ?? '');
  }

  useEffect(() => {
    refresh(tab);
    const interval = setInterval(() => refresh(tab, true), tab === 'analytics' ? 2000 : 3500);
    return () => clearInterval(interval);
  }, [tab]);

  async function save(path, method, payload, isUpdate = false) {
    setPending(true); setNotice(''); setProblem('');
    try {
      const result = await request(path, method, payload);
      if (!isUpdate || editing) resetForm(key => key + 1);
      setEditing(null);
      setNotice('Enregistré · ' + result.id + '. La liste s’actualise automatiquement.');
      await refresh(tab, true);
    } catch (error) {
      setProblem(error.message);
    } finally {
      setPending(false);
    }
  }

  const rows = values[tab] ?? [];
  const customers = values.customers ?? [];
  const products = values.products ?? [];
  const categories = values.categories ?? [];
  const title = links.find(([key])=>key===tab)[1];
  const hasForm = tab !== 'analytics';

  return <>
    <header className="top"><div className="shell"><span className="brand">Gestion des commandes</span>
      <nav aria-label="Sections">{links.map(([key,label])=><button key={key} aria-current={key===tab?'page':undefined}
        onClick={()=>{setTab(key);setEditing(null);setNotice('');setProblem('');}}>{label}</button>)}</nav>
      <button className="secondary" onClick={()=>identity.logout({redirectUri:location.origin})}>Se déconnecter</button>
    </div></header>
    <main className="shell">
      <div className="page-title"><h1>{title}</h1><button className="secondary" onClick={()=>refresh(tab)}>Actualiser</button></div>
      {problem && <p className="message error" role="alert">{problem}</p>}
      {notice && <p className="message" role="status">{notice}</p>}
      <div className={hasForm?'grid':'grid single'}>
        <section className="panel">
          <div className="panel-head"><h2>{tab==='analytics'?'Fenêtres de cinq secondes':'Liste'}</h2><span>{rows.length}</span></div>
          {!rows.length ? <p className="empty">Aucun résultat.</p> : tab==='analytics' ? <Analytics rows={rows}/>
            : tab==='orders' ? <Orders {...{rows,customers,products,save,pending}} />
            : <Catalog {...{tab,rows,categories}} edit={setEditing} />}
        </section>
        {hasForm && <section className="panel form-panel">
          <div className="panel-head"><h2>{editing?'Modifier':tab==='orders'?'Nouvelle commande':'Ajouter'}</h2></div>
          {tab==='orders' ? <OrderForm key={formKey} {...{customers,products,save,pending}} />
            : <CatalogForm key={tab+formKey+(editing?.id??'')} {...{tab,editing,categories,save,pending}}
              cancel={()=>setEditing(null)} />}
        </section>}
      </div>
    </main>
  </>;
}

const root = createRoot(document.getElementById('root'));
root.render(<main className="shell"><p role="status">Connexion en cours…</p></main>);
signIn().then(() => root.render(<App />)).catch(() => {
  root.render(<main className="shell"><p className="message error" role="alert">
    Le serveur de connexion est indisponible.</p>
    <button onClick={()=>location.reload()}>Réessayer</button></main>);
});

