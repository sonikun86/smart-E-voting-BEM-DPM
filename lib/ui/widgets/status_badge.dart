import 'package:flutter/material.dart';

class StatusBadge extends StatelessWidget {
  final String label;
  final bool isSuccess;
  final bool isWarning;
  final IconData? icon;

  const StatusBadge({
    super.key,
    required this.label,
    this.isSuccess = false,
    this.isWarning = false,
    this.icon,
  });

  @override
  Widget build(BuildContext context) {
    Color bg;
    Color fg;

    if (isSuccess) {
      bg = Colors.green.shade50;
      fg = Colors.green.shade800;
    } else if (isWarning) {
      bg = Colors.orange.shade50;
      fg = Colors.orange.shade900;
    } else {
      bg = Colors.blue.shade50;
      fg = Colors.blue.shade900;
    }

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(20),
        border: Border.merge(
          Border.all(color: fg.withOpacity(0.3), width: 1),
          const Border(),
        ),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          if (icon != null) ...[
            Icon(icon, size: 14, color: fg),
            const SizedBox(width: 4),
          ],
          Text(
            label,
            style: TextStyle(
              color: fg,
              fontSize: 12,
              fontWeight: FontWeight.w600,
            ),
          ),
        ],
      ),
    );
  }
}
