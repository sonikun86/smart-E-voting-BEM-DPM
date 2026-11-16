class VoteReceipt {
  final String receiptCode;
  final String voterNim;
  final String voterName;
  final String selectedBemName;
  final int selectedBemNumber;
  final String selectedDpmName;
  final int selectedDpmNumber;
  final DateTime timestamp;
  final String digitalSignature;

  VoteReceipt({
    required this.receiptCode,
    required this.voterNim,
    required this.voterName,
    required this.selectedBemName,
    required this.selectedBemNumber,
    required this.selectedDpmName,
    required this.selectedDpmNumber,
    required this.timestamp,
    required this.digitalSignature,
  });
}
