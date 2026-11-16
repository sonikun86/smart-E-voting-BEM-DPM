import 'package:flutter/material.dart';

class StatBar extends StatelessWidget {
  final String label;
  final String sublabel;
  final int ballotNumber;
  final int votes;
  final int totalVotes;
  final Color barColor;

  const StatBar({
    super.key,
    required this.label,
    required this.sublabel,
    required this.ballotNumber,
    required this.votes,
    required this.totalVotes,
    required this.barColor,
  });

  @override
  Widget build(BuildContext context) {
    final double percentage =
        totalVotes > 0 ? (votes / totalVotes) * 100 : 0.0;

    return Container(
      margin: const EdgeInsets.only(bottom: 16),
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: Colors.grey.shade200),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.center,
            children: [
              Container(
                width: 28,
                height: 28,
                alignment: Alignment.center,
                decoration: BoxDecoration(
                  color: barColor.withOpacity(0.15),
                  shape: BoxShape.circle,
                ),
                child: Text(
                  ballotNumber.toString(),
                  style: TextStyle(
                    fontWeight: FontWeight.bold,
                    color: barColor,
                    fontSize: 13,
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      label,
                      style: const TextStyle(
                        fontWeight: FontWeight.bold,
                        fontSize: 14,
                        color: Colors.black87,
                      ),
                    ),
                    Text(
                      sublabel,
                      style: TextStyle(
                        fontSize: 11,
                        color: Colors.grey.shade600,
                      ),
                    ),
                  ],
                ),
              ),
              Column(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Text(
                    '${percentage.toStringAsFixed(1)}%',
                    style: TextStyle(
                      fontWeight: FontWeight.bold,
                      fontSize: 16,
                      color: barColor,
                    ),
                  ),
                  Text(
                    '$votes suara',
                    style: TextStyle(
                      fontSize: 11,
                      color: Colors.grey.shade600,
                    ),
                  ),
                ],
              ),
            ],
          ),
          const SizedBox(height: 10),
          ClipRRect(
            borderRadius: BorderRadius.circular(6),
            child: LinearProgressIndicator(
              value: totalVotes > 0 ? (votes / totalVotes) : 0,
              minHeight: 10,
              backgroundColor: Colors.grey.shade200,
              valueColor: AlwaysStoppedAnimation<Color>(barColor),
            ),
          ),
        ],
      ),
    );
  }
}
