import Modal from "./Modal";

interface Props {
  open: boolean;
  title: string;
  message: string;
  confirmLabel?: string;
  danger?: boolean;
  onConfirm: () => void;
  onClose: () => void;
}
export default function ConfirmDialog({ open, title, message, confirmLabel = "Confirm", danger, onConfirm, onClose }: Props) {
  return (
    <Modal open={open} title={title} onClose={onClose} size="small">
      <p className="confirm-message">{message}</p>
      <div className="modal-actions">
        <button className="button secondary" onClick={onClose}>Cancel</button>
        <button className={`button ${danger ? "danger" : "primary"}`} onClick={() => { onConfirm(); onClose(); }}>{confirmLabel}</button>
      </div>
    </Modal>
  );
}
