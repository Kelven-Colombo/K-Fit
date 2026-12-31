export default function Chave({ ligada, aoMudar, titulo, texto }) {
  return (
    <label className="chave">
      <span><b>{titulo}</b>{texto && <small>{texto}</small>}</span>
      <input type="checkbox" role="switch" checked={ligada} onChange={(e) => aoMudar(e.target.checked)} />
      <i aria-hidden="true" />
    </label>
  );
}
